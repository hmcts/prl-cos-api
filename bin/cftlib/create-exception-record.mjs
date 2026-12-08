#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';
import net from 'node:net';
import { randomUUID } from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { parseEnv } from 'node:util';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const [input, inputPath] = process.argv.slice(2);

async function http(url, options = {}) {
  const response = await fetch(url, { ...options, signal: AbortSignal.timeout(30000) });
  const body = await response.text();
  if (!response.ok) throw new Error(`${new URL(url).pathname}: HTTP ${response.status} ${body.slice(0, 500)}`);
  try { return JSON.parse(body); } catch { return body; }
}

// The image's existing JMS receiver consumes a TextMessage from this queue.
// Publish the envelope, never CCD case data; the orchestrator owns all mapping.
function publish(body) {
  return new Promise((resolve, reject) => {
    const receipt = randomUUID();
    const socket = net.createConnection({ host: '127.0.0.1', port: 61613 });
    let buffer = '';
    let acknowledged = false;
    socket.setEncoding('utf8');
    socket.setTimeout(10000, () => socket.destroy(new Error('Local broker timed out')));
    socket.on('error', reject);
    socket.on('close', () => {
      if (!acknowledged) reject(new Error('Local broker closed before acknowledging the envelope'));
    });
    socket.on('connect', () => {
      socket.write('CONNECT\naccept-version:1.2\nhost:localhost\nlogin:admin\npasscode:admin\n\n\0');
    });
    socket.on('data', data => {
      buffer += data;
      while (buffer.includes('\0')) {
        const end = buffer.indexOf('\0');
        const frame = buffer.slice(0, end).replace(/\r\n/g, '\n').replace(/^\n+/, '');
        buffer = buffer.slice(end + 1);
        if (frame.startsWith('CONNECTED\n')) {
          // Omitting content-length makes ActiveMQ deliver a JMS TextMessage.
          socket.write(`SEND\ndestination:/queue/envelopes\ncontent-type:application/json\npersistent:true\nreceipt:${receipt}\n\n${body}\0`);
        } else if (frame.startsWith('RECEIPT\n') && frame.includes(`receipt-id:${receipt}`)) {
          acknowledged = true;
          socket.end('DISCONNECT\n\n\0');
          resolve();
        } else if (frame.startsWith('ERROR\n')) {
          socket.destroy(new Error(`Local broker rejected envelope: ${frame.slice(0, 500)}`));
        }
      }
    });
  });
}

async function run() {
  if (input === '--envelope' && inputPath) {
    const body = fs.readFileSync(inputPath, 'utf8');
    JSON.parse(body); // Syntax only: do not add or repair missing fields.
    await publish(body);
    console.log('Envelope queued unchanged. Check bulk-scan logs for its processing result.');
    return;
  }
  if (!input || input.startsWith('--') || inputPath) {
    throw new Error('Usage: node bin/cftlib/create-exception-record.mjs /path/to/test.pdf\n'
      + '   or: node bin/cftlib/create-exception-record.mjs --envelope /path/to/envelope.json');
  }
  const pdf = fs.readFileSync(input);
  const envPath = path.join(root, 'build/cftlib/bulk-scan.env');
  if (!fs.existsSync(envPath)) throw new Error('Start ./gradlew bootWithCCDBulkScan first.');
  const env = parseEnv(fs.readFileSync(envPath, 'utf8'));
  const login = await http('https://idam-api.aat.platform.hmcts.net/o/token', {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'password', scope: 'openid profile roles', client_id: 'bsp',
      client_secret: env.IDAM_CLIENT_SECRET, username: env.IDAM_USERS_PRIVATELAW_USERNAME,
      password: env.IDAM_USERS_PRIVATELAW_PASSWORD })
  });
  const lease = microservice => http('http://localhost:8489/lease', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ microservice })
  });
  const uploadService = await lease('bulk_scan_processor');
  const form = new FormData();
  form.set('classification', 'PUBLIC');
  form.set('caseTypeId', 'PRIVATELAW_ExceptionRecord');
  form.set('jurisdictionId', 'PRIVATELAW');
  form.set('files', new Blob([pdf], { type: 'application/pdf' }), path.basename(input));
  const upload = await http('http://localhost:4455/cases/documents', {
    method: 'POST', headers: { Authorization: `Bearer ${login.access_token}`, ServiceAuthorization: uploadService }, body: form
  });
  const documentId = upload.documents[0]._links.self.href.split('/').at(-1);
  const now = new Date().toISOString();
  // EXCEPTION is a production classification that creates a holding record
  // directly. Empty OCR/payment lists describe the PDF-only test scenario.
  const envelope = {
    id: randomUUID(), case_ref: null, previous_service_case_ref: null,
    po_box: 'local-test', jurisdiction: 'PRIVATELAW', container: 'privatelaw',
    zip_file_name: 'local-exception-record.zip', form_type: null,
    delivery_date: now, opening_date: now, classification: 'EXCEPTION',
    documents: [{ file_name: path.basename(input), control_number: Date.now().toString(),
      type: 'other', subtype: null, scanned_at: now, uuid: documentId, delivery_date: now }],
    payments: [], ocr_data: [], ocr_data_validation_warnings: []
  };
  const output = path.join(root, 'build/bulk-scan/envelopes', `${envelope.id}.json`);
  fs.mkdirSync(path.dirname(output), { recursive: true });
  fs.writeFileSync(output, JSON.stringify(envelope, null, 2));
  await publish(JSON.stringify(envelope));
  console.log(`Envelope queued: ${envelope.id}\nInput saved to: ${output}`);
  const service = await lease('bulk_scan_orchestrator');
  const deadline = Date.now() + 90000;
  while (Date.now() < deadline) {
    const result = await http('http://localhost:4452/searchCases?ctid=PRIVATELAW_ExceptionRecord', {
      method: 'POST', headers: { Authorization: `Bearer ${login.access_token}`,
        ServiceAuthorization: service, 'Content-Type': 'application/json' },
      body: JSON.stringify({ query: { match_phrase: { 'data.envelopeId': envelope.id } } })
    });
    const record = result.cases?.find(record => (record.case_data || record.data)?.envelopeId === envelope.id);
    if (record) {
      console.log(`Exception record: ${record.id}\nhttp://localhost:3000/cases/case-details/${record.id}`);
      return;
    }
    await new Promise(resolve => setTimeout(resolve, 1000));
  }
  throw new Error('No exception record found within 90 seconds. Check ./bin/cftlib/bulk-scan.sh logs.');
}

run().catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});

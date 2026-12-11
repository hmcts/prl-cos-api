import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { loadBulkScanCredentials } from './bulk-scan-credentials.mjs';

const source = path.dirname(fileURLToPath(import.meta.url));
const credentials = {
  IDAM_CLIENT_SECRET: 'literal$NAME ${NAME} $$ # \' " \\ 日本語',
  IDAM_USERS_PRIVATELAW_USERNAME: 'test+bulk@example.invalid',
  IDAM_USERS_PRIVATELAW_PASSWORD: '  password$VALUE#literal\'"\\\nnext-line\t  '
};

function fixture(t) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), 'prl-bulk-scan-credentials-'));
  t.after(() => fs.rmSync(root, { recursive: true, force: true }));
  for (const directory of ['bin/cftlib', 'build/cftlib', 'docker/bulk-scan', 'commands']) {
    fs.mkdirSync(path.join(root, directory), { recursive: true });
  }
  for (const file of ['bulk-scan.sh', 'bulk-scan-credentials.mjs']) {
    fs.copyFileSync(path.join(source, file), path.join(root, 'bin/cftlib', file));
  }
  fs.copyFileSync(path.join(source, '../../docker/bulk-scan/compose.yaml'), path.join(root, 'docker/bulk-scan/compose.yaml'));
  return {
    root,
    cache: path.join(root, 'build/cftlib/bulk-scan.json'),
    capture: path.join(root, 'compose-call.json'),
    env: {
      ...process.env,
      PATH: [path.join(root, 'commands'), path.dirname(process.execPath), process.env.PATH].join(path.delimiter),
      BULK_SCAN_TEST_ROOT: root
    }
  };
}

function command(root, name, code) {
  fs.writeFileSync(path.join(root, 'commands', name), `#!/usr/bin/env node\n${code}`, { mode: 0o755 });
}

function mockDocker(root) {
  command(root, 'docker', `
    const fs = require('node:fs'), path = require('node:path');
    const keys = ['IDAM_CLIENT_SECRET', 'IDAM_USERS_PRIVATELAW_USERNAME', 'IDAM_USERS_PRIVATELAW_PASSWORD'];
    fs.writeFileSync(path.join(process.env.BULK_SCAN_TEST_ROOT, 'compose-call.json'), JSON.stringify({
      args: process.argv.slice(2), credentials: Object.fromEntries(keys.map(key => [key, process.env[key]]))
    }));
  `);
}

test('fetches credentials without changing special characters and reuses the protected cache', t => {
  const f = fixture(t);
  const secrets = Object.fromEntries(Object.entries(credentials).map(([key, value]) => [key.toLowerCase().replaceAll('_', '-'), value]));
  fs.writeFileSync(path.join(f.root, 'secrets.json'), JSON.stringify(secrets));
  command(f.root, 'az', `
    if (process.env.BULK_SCAN_TEST_NO_FETCH) process.exit(1);
    const fs = require('node:fs'), path = require('node:path');
    const args = process.argv.slice(2);
    if (args.at(-1) !== 'json') process.exit(1);
    const secrets = JSON.parse(fs.readFileSync(path.join(process.env.BULK_SCAN_TEST_ROOT, 'secrets.json')));
    console.log(JSON.stringify(secrets[args[args.indexOf('--name') + 1]]));
  `);
  command(f.root, 'curl', 'process.exit(0);');
  mockDocker(f.root);
  const script = path.join(f.root, 'bin/cftlib/bulk-scan.sh');
  execFileSync('bash', [script, 'start'], { env: f.env });
  assert.deepEqual(loadBulkScanCredentials(f.cache), credentials);
  assert.equal(fs.statSync(f.cache).mode & 0o777, 0o600);
  assert.deepEqual(JSON.parse(fs.readFileSync(f.capture)).credentials, credentials);
  execFileSync('bash', [script, 'start'], { env: { ...f.env, BULK_SCAN_TEST_NO_FETCH: 'true' } });
  assert.deepEqual(loadBulkScanCredentials(f.cache), credentials);
});

test('the real Compose parser and PDF helper receive the same literal credentials', t => {
  const f = fixture(t);
  fs.writeFileSync(f.cache, JSON.stringify(credentials), { mode: 0o600 });
  const output = execFileSync(process.execPath, [path.join(f.root, 'bin/cftlib/bulk-scan-credentials.mjs'), 'config', '--format', 'json'], {
    env: { ...process.env, IDAM_CLIENT_SECRET: 'wrong-parent-value' }, encoding: 'utf8'
  });
  // Compose doubles dollar signs when printing configuration that can be reused as input.
  const actual = JSON.parse(output.replaceAll('$$', '$')).services.orchestrator.environment;
  for (const [key, value] of Object.entries(loadBulkScanCredentials(f.cache))) assert.equal(actual[key], value);
});

test('invalid caches fail without exposing their contents', t => {
  const f = fixture(t);
  for (const content of ['{"IDAM_CLIENT_SECRET":"sensitive-test-value"', '{}', '{"IDAM_CLIENT_SECRET":null}']) {
    fs.writeFileSync(f.cache, content);
    assert.throws(() => loadBulkScanCredentials(f.cache), error => !error.message.includes('sensitive-test-value'));
  }
});

test('stop and logs still work without a credential cache', t => {
  const f = fixture(t);
  mockDocker(f.root);
  for (const action of ['stop', 'logs']) {
    execFileSync('bash', [path.join(f.root, 'bin/cftlib/bulk-scan.sh'), action], { env: f.env });
    assert.equal(JSON.parse(fs.readFileSync(f.capture)).args.at(-1), action);
    assert.equal(fs.existsSync(f.cache), false);
  }
});

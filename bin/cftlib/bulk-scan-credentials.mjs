import fs from 'node:fs';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const credentialKeys = ['IDAM_CLIENT_SECRET', 'IDAM_USERS_PRIVATELAW_USERNAME', 'IDAM_USERS_PRIVATELAW_PASSWORD'];

export function loadBulkScanCredentials(file = path.join(root, 'build/cftlib/bulk-scan.json')) {
  let credentials;
  try {
    credentials = JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch {
    throw new Error('Cannot read bulk-scan credentials. Remove build/cftlib/bulk-scan.json and restart bootWithCCDBulkScan.');
  }
  for (const key of credentialKeys) {
    if (typeof credentials?.[key] !== 'string' || credentials[key].length === 0) {
      throw new Error(`Missing bulk-scan credential: ${key}`);
    }
  }
  return Object.fromEntries(credentialKeys.map(key => [key, credentials[key]]));
}

if (process.argv[1] && fs.realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try {
    const args = process.argv.slice(2);
    // Stop/logs can validate Compose's configuration even when the cache is absent.
    const credentials = ['stop', 'logs'].includes(args[0])
      ? Object.fromEntries(credentialKeys.map(key => [key, 'unused']))
      : loadBulkScanCredentials();
    const result = spawnSync('docker', [
      'compose', '--project-name', 'prl-bulk-scan-local',
      '-f', path.join(root, 'docker/bulk-scan/compose.yaml'), ...args
    ], {
      env: { ...process.env, ...credentials },
      stdio: 'inherit'
    });
    if (result.error) throw result.error;
    process.exitCode = result.status ?? 1;
  } catch (error) {
    console.error(error.message);
    process.exitCode = 1;
  }
}

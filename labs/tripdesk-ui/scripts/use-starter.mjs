// Restores src/ from src.starter/ (created by `npm run use-solution`).
import { cpSync, existsSync, rmSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const src = join(root, 'src');
const backup = join(root, 'src.starter');

if (!existsSync(backup)) { console.error('No src.starter/ backup found: nothing to restore.'); process.exit(1); }
rmSync(src, { recursive: true, force: true });
cpSync(backup, src, { recursive: true });
rmSync(backup, { recursive: true, force: true });
console.log('Restored src/ from src.starter/ and removed the backup.');

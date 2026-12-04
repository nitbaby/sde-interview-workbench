// Copies solution/* over src/, after backing up your current src/ to src.starter/ (once).
// Undo with:  npm run use-starter
import { cpSync, existsSync, readdirSync, rmSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const src = join(root, 'src');
const backup = join(root, 'src.starter');
const solution = join(root, 'solution');

if (!existsSync(solution)) { console.error('solution/ not found'); process.exit(1); }
if (existsSync(backup)) {
  console.log('src.starter/ already exists: keeping that backup (your original work) and NOT overwriting it.');
} else {
  cpSync(src, backup, { recursive: true });
  console.log('Backed up src/ -> src.starter/');
}
rmSync(src, { recursive: true, force: true });
cpSync(solution, src, { recursive: true });
console.log(`Copied solution/ -> src/ (${readdirSync(src).length} files). Run: npm run test:all`);
console.log('Restore your version with: npm run use-starter');

#!/usr/bin/env node
// Checks every external link in the day front-matter ("deeper" + task "links").
// Usage: node scripts/check-links.mjs [--day 12] [--json]
// Exit code 1 if any link is definitively broken (404/410/DNS). 403/429/timeouts are reported as "unsure"
// because many sites (LeetCode, O'Reilly...) block automated clients.
import { readdirSync, readFileSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..', 'content', 'days');
const only = process.argv.includes('--day') ? Number(process.argv[process.argv.indexOf('--day') + 1]) : null;
const UA = 'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Safari/537.36';

const links = new Map(); // url -> [days]
for (const f of readdirSync(root).filter((f) => f.endsWith('.md')).sort()) {
  const raw = readFileSync(join(root, f), 'utf8');
  const fm = JSON.parse(raw.match(/^---\n([\s\S]*?)\n---/)[1]);
  if (only && fm.day !== only) continue;
  const urls = [...(fm.deeper ?? []), ...fm.tasks.flatMap((t) => t.links ?? [])].map((l) => l.url);
  for (const u of urls) links.set(u, [...(links.get(u) ?? []), fm.day]);
}

async function check(url) {
  for (const method of ['HEAD', 'GET']) {
    try {
      const r = await fetch(url, { method, redirect: 'follow', signal: AbortSignal.timeout(20000), headers: { 'user-agent': UA, accept: 'text/html,*/*' } });
      if (r.ok) return { status: 'ok', code: r.status };
      if (method === 'GET' || ![403, 404, 405, 429, 501].includes(r.status)) {
        return { status: [404, 410].includes(r.status) ? 'broken' : 'unsure', code: r.status };
      }
    } catch (e) {
      if (method === 'GET') return { status: /ENOTFOUND/.test(String(e.cause ?? e)) ? 'broken' : 'unsure', code: String(e.cause?.code ?? e.name) };
    }
  }
}

const results = [];
const queue = [...links.keys()];
await Promise.all(Array.from({ length: 8 }, async () => {
  while (queue.length) { const u = queue.shift(); results.push({ url: u, days: links.get(u), ...(await check(u)) }); }
}));
results.sort((a, b) => a.days[0] - b.days[0]);
if (process.argv.includes('--json')) console.log(JSON.stringify(results, null, 2));
else for (const r of results.filter((r) => r.status !== 'ok')) console.log(`${r.status.toUpperCase().padEnd(7)} ${String(r.code).padEnd(10)} day ${r.days.join(',')}  ${r.url}`);
const c = (s) => results.filter((r) => r.status === s).length;
console.log(`\n${results.length} links: ${c('ok')} ok, ${c('unsure')} unsure, ${c('broken')} broken`);
process.exit(c('broken') ? 1 : 0);

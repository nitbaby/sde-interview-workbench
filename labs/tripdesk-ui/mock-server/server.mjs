// Tiny zero-dependency mock of the TripDesk API (day 25/26 lab).  Node 18+.
//
//   node mock-server/server.mjs                 # port 8099, CORS OFF, no latency, no failures
//   CORS=1 node mock-server/server.mjs          # CORS on for http://localhost:5190
//   CORS=1 CORS_ORIGIN='*' ...                  # or choose the allowed origin
//   LATENCY_MS=400 FAIL_RATE=0.3 node ...       # slow and flaky (FAIL_RATE: 0..1 chance of a 500 per request)
//   PORT=9000 node ...
//
// Per-request overrides (query string):  ?delay=1500   ?fail=1   ?failRate=0.5
//
// Endpoints
//   GET    /api/trips?destination=&page=0&size=50   -> 200 {content:[...], page, size, totalElements}
//   GET    /api/trips/:id                           -> 200 Trip | 404
//   POST   /api/trips                               -> 201 Trip | 422 problem+json with `errors` map | 400 bad JSON
//   DELETE /api/trips/:id                           -> 204 | 404.  Trip 13 ("Atlantis") ALWAYS fails with 500,
//                                                      handy for demonstrating optimistic-delete rollback.
//   POST   /api/__reset                             -> 204, restores the seed data
//   GET    /api/health                              -> 200 {status:"UP"}
import http from 'node:http';
import { fileURLToPath } from 'node:url';

const flag = (v) => ['1', 'true', 'yes', 'on'].includes(String(v ?? '').toLowerCase());
const num = (v, d) => (v !== undefined && v !== null && v !== '' && Number.isFinite(Number(v)) ? Number(v) : d);

export function startServer(overrides = {}) {
  const cfg = {
    port: num(process.env.PORT, 8099),
    cors: flag(process.env.CORS),
    corsOrigin: process.env.CORS_ORIGIN ?? 'http://localhost:5190',
    latencyMs: num(process.env.LATENCY_MS, 0),
    failRate: num(process.env.FAIL_RATE, 0),
    quiet: false,
    ...overrides,
  };

  // ------------------------------------------------------------------ data
  const isoDay = (offsetDays) => {
    const d = new Date();
    d.setDate(d.getDate() + offsetDays);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  };
  const seed = () => [
    { id: 1, destination: 'Lisbon', startDate: isoDay(30), nights: 5, travellers: 2 },
    { id: 2, destination: 'Tokyo', startDate: isoDay(60), nights: 10, travellers: 2 },
    { id: 3, destination: 'Reykjavik', startDate: isoDay(45), nights: 4, travellers: 3 },
    { id: 4, destination: 'Rome', startDate: isoDay(20), nights: 3, travellers: 2 },
    { id: 5, destination: 'Lima', startDate: isoDay(90), nights: 8, travellers: 4 },
    { id: 6, destination: 'Cairo', startDate: isoDay(75), nights: 6, travellers: 2 },
    { id: 13, destination: 'Atlantis', startDate: isoDay(120), nights: 7, travellers: 1 }, // delete always fails
  ];
  let trips = seed();
  let nextId = 100;

  // ------------------------------------------------------------------ helpers
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

  function corsHeaders(req) {
    if (!cfg.cors) return {};
    return {
      'Access-Control-Allow-Origin': cfg.corsOrigin,
      Vary: 'Origin',
      'Access-Control-Expose-Headers': 'Location',
    };
  }

  function send(req, res, status, body, extra = {}) {
    const isProblem = extra['Content-Type'] === 'application/problem+json';
    const payload = body === undefined ? '' : JSON.stringify(body);
    res.writeHead(status, {
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
      ...corsHeaders(req),
      ...extra,
      ...(isProblem ? { 'Content-Type': 'application/problem+json' } : {}),
    });
    res.end(payload);
  }

  function problem(req, res, status, title, detail, extra = {}) {
    const url = new URL(req.url, 'http://x');
    send(
      req,
      res,
      status,
      { type: `https://tripdesk.example/problems/${title.toLowerCase().replace(/\W+/g, '-')}`, title, status, detail, instance: url.pathname, ...extra },
      { 'Content-Type': 'application/problem+json' },
    );
  }

  async function readJson(req) {
    const chunks = [];
    let size = 0;
    for await (const c of req) {
      size += c.length;
      if (size > 1_000_000) throw Object.assign(new Error('payload too large'), { status: 413 });
      chunks.push(c);
    }
    const text = Buffer.concat(chunks).toString('utf8');
    if (!text.trim()) return {};
    try {
      return JSON.parse(text);
    } catch {
      throw Object.assign(new Error('Request body is not valid JSON'), { status: 400 });
    }
  }

  // Validation rules. The client form in src/validation.ts should mirror these.
  function validate(b) {
    const errors = {};
    const dest = typeof b.destination === 'string' ? b.destination.trim() : '';
    if (!dest) errors.destination = 'Destination is required';
    else if (dest.length < 2 || dest.length > 60) errors.destination = 'Destination must be 2-60 characters';

    if (typeof b.startDate !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(b.startDate) || Number.isNaN(Date.parse(b.startDate))) {
      errors.startDate = 'Start date is required (YYYY-MM-DD)';
    } else if (b.startDate < isoDay(0)) {
      errors.startDate = 'Start date cannot be in the past';
    }
    if (!Number.isInteger(b.nights) || b.nights < 1 || b.nights > 60) errors.nights = 'Nights must be a whole number between 1 and 60';
    if (!Number.isInteger(b.travellers) || b.travellers < 1 || b.travellers > 9) errors.travellers = 'Travellers must be a whole number between 1 and 9';

    // server-only rule: the client cannot know this one, so the UI must be able to show it
    if (!errors.destination && !errors.startDate && trips.some((t) => t.destination.toLowerCase() === dest.toLowerCase() && t.startDate === b.startDate)) {
      errors.destination = 'Destination is already booked for this start date';
    }
    return errors;
  }

  // ------------------------------------------------------------------ router
  async function handle(req, res) {
    const url = new URL(req.url, 'http://localhost');
    const path = url.pathname.replace(/\/+$/, '') || '/';
    const q = url.searchParams;

    // CORS preflight. With CORS off we answer without any Access-Control-* headers: the browser then blocks the real request.
    if (req.method === 'OPTIONS') {
      if (!cfg.cors) return problem(req, res, 404, 'No CORS', 'CORS is disabled on this mock server. Start it with CORS=1.');
      res.writeHead(204, {
        ...corsHeaders(req),
        'Access-Control-Allow-Methods': 'GET,POST,DELETE,OPTIONS',
        'Access-Control-Allow-Headers': 'Content-Type,Authorization',
        'Access-Control-Max-Age': '3600',
      });
      return res.end();
    }

    if (path === '/api/health') return send(req, res, 200, { status: 'UP', cors: cfg.cors });
    if (path === '/api/__reset' && req.method === 'POST') {
      trips = seed();
      nextId = 100;
      return send(req, res, 204);
    }

    // artificial latency / random failure (env defaults, per-request override via query)
    const delay = num(q.get('delay'), cfg.latencyMs);
    if (delay > 0) await sleep(delay);
    const failRate = q.get('fail') === '1' ? 1 : num(q.get('failRate'), cfg.failRate);
    if (failRate > 0 && Math.random() < failRate) {
      return problem(req, res, 500, 'Injected failure', 'Random failure injected by the mock server (FAIL_RATE / ?fail=1).');
    }

    if (path === '/api/trips' && req.method === 'GET') {
      const needle = (q.get('destination') ?? '').trim().toLowerCase();
      const size = Math.min(Math.max(num(q.get('size'), 50), 1), 200);
      const page = Math.max(num(q.get('page'), 0), 0);
      const all = trips.filter((t) => t.destination.toLowerCase().includes(needle));
      return send(req, res, 200, { content: all.slice(page * size, page * size + size), page, size, totalElements: all.length });
    }

    if (path === '/api/trips' && req.method === 'POST') {
      let body;
      try {
        body = await readJson(req);
      } catch (e) {
        return problem(req, res, e.status ?? 400, e.status === 413 ? 'Payload too large' : 'Malformed JSON', e.message);
      }
      const errors = validate(body ?? {});
      if (Object.keys(errors).length) {
        return problem(req, res, 422, 'Validation failed', `${Object.keys(errors).length} field(s) are invalid`, { errors });
      }
      const trip = { id: nextId++, destination: body.destination.trim(), startDate: body.startDate, nights: body.nights, travellers: body.travellers };
      trips.push(trip);
      return send(req, res, 201, trip, { Location: `/api/trips/${trip.id}` });
    }

    const m = path.match(/^\/api\/trips\/(\d+)$/);
    if (m) {
      const id = Number(m[1]);
      const trip = trips.find((t) => t.id === id);
      if (!trip) return problem(req, res, 404, 'Trip not found', `No trip with id ${id}`);
      if (req.method === 'GET') return send(req, res, 200, trip);
      if (req.method === 'DELETE') {
        if (id === 13) return problem(req, res, 500, 'Delete failed', 'Atlantis cannot be deleted (this trip always fails, on purpose).');
        trips = trips.filter((t) => t.id !== id);
        return send(req, res, 204);
      }
      return problem(req, res, 405, 'Method not allowed', `${req.method} ${path}`, {});
    }

    return problem(req, res, 404, 'Not found', `${req.method} ${path}`);
  }

  const server = http.createServer((req, res) => {
    handle(req, res).catch((e) => {
      console.error(e);
      if (!res.headersSent) problem(req, res, 500, 'Internal error', String(e?.message ?? e));
      else res.end();
    });
    if (!cfg.quiet) res.on('finish', () => console.log(`${req.method} ${req.url} -> ${res.statusCode}`));
  });

  return new Promise((resolve) => {
    server.listen(cfg.port, () => {
      if (!cfg.quiet) {
        console.log(`TripDesk mock API on http://localhost:${cfg.port}/api`);
        console.log(`  CORS:    ${cfg.cors ? `ON (allowed origin ${cfg.corsOrigin})` : 'OFF (cross-origin browser calls will be blocked; set CORS=1)'}`);
        console.log(`  latency: ${cfg.latencyMs} ms   failRate: ${cfg.failRate}   (Atlantis, id 13, always fails to delete)`);
      }
      resolve(server);
    });
  });
}

if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  startServer();
}

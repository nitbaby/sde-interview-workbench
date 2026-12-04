# TripDesk UI lab (days 25-26)

Vite + React 18 + TypeScript + TanStack Query v5, talking to a tiny zero-dependency Node mock of the TripDesk API.
Standalone: it has its own `package.json` and lockfile, separate from the workbench app at the repo root.

Requires Node 20+. Ports used: **5190** (Vite dev), **5191** (preview), **8099** (mock API).

```bash
cd labs/tripdesk-ui
npm install
npm test            # baseline: must be GREEN on the starter (empty state, list, error, debounce, plain delete)
npm run test:todo   # your tasks: FAILS on the starter by design, goes green as you implement them
npm run test:all    # both files
```

## Run it
Two terminals:
```bash
npm run mock        # http://localhost:8099/api   (CORS OFF by default)
npm run dev         # http://localhost:5190       (calls the API cross-origin on purpose)
```
Open http://localhost:5190 with the browser console visible. The list will not load: that is task 1.

## Mock API (`mock-server/server.mjs`)
| Request | Result |
|---|---|
| `GET /api/trips?destination=ro` | `200 {content:[...], page, size, totalElements}`, case-insensitive "contains" filter |
| `POST /api/trips` `{destination,startDate,nights,travellers}` | `201` + `Location`, or `422 application/problem+json` with an `errors` map |
| `DELETE /api/trips/:id` | `204` / `404`. Trip **13 "Atlantis" always answers 500** so you can watch the rollback |
| `POST /api/__reset`, `GET /api/health` | reset seed data / liveness |

Validation rules (the client must mirror them): destination 2-60 chars; start date today or later; nights 1-60 (integer);
travellers 1-9 (integer). Server-only rule: the same destination on the same start date is rejected with a `422` on `destination`.

Knobs (env vars when starting, or per request via query string):
```bash
CORS=1 npm run mock                       # same as: npm run mock:cors   (allows http://localhost:5190)
CORS=1 CORS_ORIGIN='*' npm run mock       # choose the allowed origin
LATENCY_MS=800 npm run mock               # slow server: watch loading states and optimistic UI
FAIL_RATE=0.3 npm run mock                # 30% of requests answer 500
curl 'localhost:8099/api/trips?delay=2000'   # per-request: ?delay=ms  ?fail=1  ?failRate=0.5
curl -s -X POST localhost:8099/api/trips -H 'Content-Type: application/json' -d '{"destination":"","nights":0}'   # see the 422
```

## Your tasks
Code lives in `src/`; each TODO is marked in the source.

1. **CORS, two ways** (day 26). With the mock on defaults and `npm run dev`, the browser blocks the calls.
   - Read the exact console error. Why does `GET` fail, and why would a `POST` with JSON fail earlier (preflight)? Look at the Network tab.
   - **Fix A, server opts in**: restart the mock as `CORS=1 npm run mock`; reload; check the `Access-Control-Allow-Origin` response header.
     Try `CORS_ORIGIN=http://localhost:9999` and see it fail again (the origin must match exactly).
   - **Fix B, one origin via proxy**: stop using CORS entirely: `npm run dev:proxy` (Vite `--mode proxy`; see `vite.config.ts` and `.env.proxy`).
     The app calls `/api` on :5190 and Vite forwards it, so the browser never makes a cross-origin request.
   - Which one matches production (nginx, ALB or CloudFront in front of one domain)? What breaks with `*` once cookies are involved?
2. **Create form** (`src/validation.ts`, `src/TripForm.tsx`): client validation that mirrors the server rules, no request when invalid,
   POST when valid, then show the server's `errors` map next to the fields on a 422 (try creating Lisbon on its seed date, or turn off your client checks and watch the server answer).
3. **Optimistic delete with rollback** (`useDeleteTrip` in `src/useTrips.ts`): remove the row on click, restore it if the server fails.
   Try it with Atlantis. Add `LATENCY_MS=1500` to feel the difference.
4. **Explain** what `queryKey` does and why typing fast does not fire ten requests (`useDebounced` + `queryKey`). Look at the requests in the Network tab.
5. **Bundle analysis**: `npm run analyze` writes `dist/stats.html` (treemap). What is the biggest chunk? Move `TripForm` behind
   `React.lazy` + `Suspense` and see what changes (the tests still need to pass: how will you handle the async import in them?).
6. **Lighthouse** (needs Chrome): `npm run mock`, `npm run build && npm run preview`, then in another terminal
   `npx lighthouse http://localhost:5191 --view` (or Chrome DevTools, Lighthouse tab). Record LCP, INP/TBT, CLS and the top opportunity.
   Note that `vite preview` sends no compression or long-lived cache headers; compare with the nginx setup below.
7. **Serve it from nginx** (day 26): see `Dockerfile`, `nginx.conf`, `docker-compose.yaml`. Check
   `curl -I localhost:8080/assets/<hashed>.js` for `immutable` and `curl -I localhost:8080/` for `no-cache`, and `curl localhost:8080/api/trips` through the same origin.

## The solution
`solution/` contains full replacement files for `src/` that turn every test green.
```bash
npm run use-solution   # backs up your src/ to src.starter/ (once), then copies solution/* over src/
npm run test:all       # 16 tests green
npm run use-starter    # put your own src/ back (and delete the backup)
```
Peek only after a real attempt. `src.starter/` is gitignored.

## Test layout
| File | Purpose |
|---|---|
| `tests/trips.test.tsx` | baseline, green on the starter: empty state, list, load error, debounced search, plain delete, `useDebounced` |
| `tests/todo.test.tsx` | your tasks: `validateTrip`, create form (client errors, POST body, 422 mapping, generic failure), optimistic delete and rollback |
| `tests/helpers.tsx` | in-memory fake of the API installed as global `fetch` (no network, no MSW); `deferred()` freezes the server mid-request |

## Docker / nginx (UNVERIFIED)
`Dockerfile`, `nginx.conf` and `docker-compose.yaml` follow the day-26 lesson but were written without a Docker daemon:
they have never been built or run, and `nginx.conf` was never checked with `nginx -t`. Expect to fix small things.
```bash
docker compose up --build   # UI on http://localhost:8080, /api proxied to the mock-api service
```

## Verified vs not
Verified when this lab was built (Node 20.15): `npm install`, `npm test`, `npm run test:todo` failing as designed,
`npm run use-solution` then `npm run test:all` green, `npm run build`, `npm run analyze`, every mock endpoint with curl
(including 422, CORS on/off and preflight), and the Vite dev proxy and preview proxy with curl.
Not verified: the CORS error and Lighthouse in a real browser, and everything Docker/nginx.
`npm audit` reports advisories in dev-only test tooling (vitest 3 line, same version family as the workbench root); they do not ship in the build.

# SDE Interview Workbench

A **30-day, hands-on study plan** for Senior Software Engineer interviews, with a small web app to track progress, see what's next, and test yourself.

**Covers:** Java · Spring Boot · Data Structures & Algorithms · System Design · Docker & Kubernetes · AWS · React/TypeScript & full stack · Agentic AI (tool use, RAG, MCP, agents) · Behavioral & mock interviews.

## How it works
- **30 days, ~3 hours each.** Every day mixes a *learn* block, a runnable *hands-on lab*, and a daily DSA *practice* set. Days 7, 14, 21 and 30 are review/mock days.
- **One thread project, TripDesk** (`docs/CAPSTONE.md`): a travel-booking service you build as you go: Spring API → Docker → Kubernetes → AWS → React UI → AI agent.
- **Runnable labs** (`labs/`): ~40 hands-on exercises with self-checking starters and reference solutions: Java, 21 DSA problems with a local test harness, a Spring Boot capstone, system-design experiments, a React UI, and AI agent/RAG/MCP labs. See [`labs/README.md`](labs/README.md) for what's verified.
- **Go deeper**: every day links 3-5 primary sources (official docs, specs, papers, books) so you can study further.
- **Dashboard**: overall progress, per-track progress, streak, today's tasks, upcoming days, weakest quiz areas.
- **Quizzes**: 65 scenario questions with explanations, by topic or mixed, with history and "retry missed".
- **Private by design**: progress lives in your browser's `localStorage`. No accounts, no server, no tracking. Export/import JSON in Settings.

| Week | Theme |
|---|---|
| 1 | Java & DSA foundations (collections, streams, concurrency, JVM) |
| 2 | Spring Boot & backend craft (REST, JPA, security, testing, Kafka) |
| 3 | System design & containers (framework, data layer, caching, case studies, Docker) |
| 4 | Kubernetes, AWS, React, Agentic AI, behavioral, final mocks |

## Run it
Requires Node 20+.
```bash
npm install
npm run dev        # http://localhost:5173
npm test           # validates all content (days, quizzes, labs, links) + unit tests
npm run check:links  # checks every external link (slow; also runs monthly in CI)
npm run build      # static site in dist/
```

## Publish it
The output is a static site (hash routing, relative paths), so it works on any host.

**GitHub Pages (included):** push to `main`, then in *Settings → Pages* choose **Source: GitHub Actions**. `.github/workflows/deploy.yml` tests, builds and deploys.

Others: upload `dist/` to Netlify, Cloudflare Pages, S3 + CloudFront, or `npx serve dist`.

Before going public, customise `content/meta.json` (title, tagline, weeks). Set `repoUrl` there (e.g. `https://github.com/you/repo`) so lab paths in the app become clickable links. Review the license.

## Project layout
```
content/
  meta.json          title, tagline, weeks
  tracks.json        topics, colours, icons
  days/day-NN.md     one file per day: JSON front-matter (tasks) + Markdown lesson/lab
  quizzes/<track>.json
labs/                runnable labs (Java, DSA, TripDesk, system design, React, AI)
docs/CAPSTONE.md     the TripDesk project spec
src/                 React + TypeScript app (Vite, no backend)
```
Plan changes need **no code changes**: edit `content/` and `npm test` validates it. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Adapting it
Fork and change the tracks and days to fit another role (data engineering, mobile, SRE...) or a different length. `meta.totalDays` and the day files are the only coupling.

## Known notes
- `npm audit` reports advisories in Vitest's test runner (dev-only, not shipped). Fixes require Vitest 5 (Node 22+); upgrade `vitest` if your environment allows.
- Labs are verified as listed in [`labs/README.md`](labs/README.md); the Docker, Kubernetes, Redis, Kafka and live-LLM parts are not.
- LeetCode and a few publishers block automated link checks, so `npm run check:links` reports them as "unsure", not broken.
- Some external links (LeetCode, vendor docs) can change. Open an issue or PR if you find a broken one.
- Technical content reflects practices as of late 2026; verify version-specific details against official docs.

## License
Code: MIT (see `LICENSE`). If you want the learning content under a different license (e.g. CC BY-SA 4.0), add a `content/LICENSE` before publishing.

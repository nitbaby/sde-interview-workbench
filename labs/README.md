# Labs

Runnable companions to the daily lessons. Each lab has a README with tasks, a **starter** with self-checks that FAIL until you implement the TODOs, and a reference **solution**. Try the starter first; peek only when stuck.

| Folder | Plan days | What it is | Needs |
|---|---|---|---|
| [`java/`](java) | 1-6 | equals/hashCode, LRU, generics, streams, sealed types, races, deadlock, CompletableFuture, virtual threads, memory leaks | JDK 21 |
| [`dsa/`](dsa) | 1-18 | 21 problems with a local test harness (`./run.sh TwoSum`) | JDK 17+ |
| [`tripdesk/`](tripdesk) | 8-13, 17-18, 20, 22-23 | Spring Boot reference capstone + Dockerfile, Compose, Kubernetes manifests | JDK 21, Docker (optional) |
| [`system-design/`](system-design) | 15-18 | estimation, rate limiters, consistent hashing, ID generation, cache stampede, SQL indexes | JDK 21 |
| [`tripdesk-ui/`](tripdesk-ui) | 25-26 | React + TanStack Query UI against a mock API, with failing tests to make green | Node 20+ |
| [`ai/`](ai) | 27-28 | tool-use agent, RAG with evals, planner agent with safety rails, MCP server | Python 3.10+, Node 20+ |

Everything runs **offline** by default (the AI labs use a scripted fake model; `--live` is optional).

## What has been verified
Checked by actually running it on the author's machine (macOS, JDK 21, Node 20, Python 3.12):

| Lab | Status |
|---|---|
| `java/` | starters fail with clear messages; all solutions pass; concurrency labs run 3x |
| `dsa/` | 21/21 solutions pass; 21/21 starters report unsolved; timeout guard and 9 mutations tested |
| `system-design/` (Java labs 01-05) | starters fail, solutions pass |
| `tripdesk/` | `mvn test`: 38 run, 0 failed, 1 skipped (Testcontainers needs Docker); app run and exercised with curl; `secure` profile checked; `docker compose config` and `kubectl kustomize` render |
| `tripdesk-ui/` | starter tests green; TODO tests fail by design; with the solution all 16 pass; build passes; mock API checked with curl |
| `ai/` | pytest 26 + 17 + 14 pass; MCP server builds and its 6 tests pass |

## NOT verified (treat as likely-correct, but unproven)
- Docker image builds, Compose runs, health checks, nginx config (no Docker daemon was available).
- Kubernetes manifests on a live cluster; HPA behaviour.
- Redis, Kafka and Postgres integrations: the Lua scripts, `redis`/`kafka`/`postgres` profiles, `system-design/06-sql-index`.
- The Testcontainers test (skipped without Docker).
- Live LLM mode in `ai/` (`--live`), and a real browser for CORS/Lighthouse tasks in `tripdesk-ui/`.
- CI example workflows on GitHub Actions.

If one of these breaks for you, please open an issue or PR.

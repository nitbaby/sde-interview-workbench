# System design labs (days 15-19)

Small, runnable, self-checking labs that turn the day-15..19 reading into code. Each Java lab is a **single
self-contained file** (run it with the JDK's single-file launcher, JDK 17+; built and tested on JDK 21):

```bash
cd labs/system-design/02-rate-limiter
java RateLimiters.java           # starter: prints PASS/FAIL per check, exit code 1 until you finish the TODOs
java solution/RateLimiters.java  # reference solution: all PASS, exit code 0
```
Peek at `solution/` only after trying. `./run-all.sh` runs every starter, `./run-all.sh solution` runs every solution.

| Lab | Day | What you do | Verified? |
|---|---|---|---|
| `01-estimation/` | 15 | Fill in assumptions for URL shortener, chat, photos, TripDesk; the calculator prints QPS / peak / storage / egress and checks the orders of magnitude | yes (Java) |
| `02-rate-limiter/` | 17-18 | Token bucket and sliding-window counter with an injected clock, thread-safe; see the fixed-window 2x boundary burst; `redis/` has the Lua versions | Java yes; **`redis/` NOT verified** (no Redis) |
| `03-consistent-hashing/` | 16 | Ring with virtual nodes; ~1/N keys move on add/remove; distribution stats printed | yes (Java) |
| `04-id-generation/` | 18 | Base62, range-allocation allocator (+ scramble), hash with collision check; concurrency tests | yes (Java) |
| `05-cache-stampede/` | 17 | 200 threads hit an expired hot key; implement single-flight so the loader runs once | yes (Java) |
| `06-sql-index/` | 16 | Postgres + 2M rows + `EXPLAIN (ANALYZE, BUFFERS)` tasks, compose file | **NOT verified** (no Docker/Postgres) |

## Suggested order and interview angles
1. **Estimation**: do it before looking at the checks; say your assumptions out loud, that is the senior signal.
2. **Consistent hashing**: explain why `hash % N` reshuffles ~everything and what virtual nodes buy you (evenness, smoother rebalancing).
3. **Rate limiter**: explain why fixed window allows 2x bursts, what token bucket allows on purpose, why the Redis version needs Lua (atomicity).
4. **ID generation**: compare the three approaches (hash/collisions, counter bottleneck, range leasing + gaps).
5. **Stampede**: single-flight, TTL jitter, stale-while-revalidate, negative caching.
6. **Indexes**: composite column order, covering indexes, low cardinality, write amplification.

Tip: after passing, rewrite one lab from scratch in 30 minutes without peeking; that is the interview condition.

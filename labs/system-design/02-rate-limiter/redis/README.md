# Redis versions of the rate limiters

> **NOT VERIFIED.** These scripts were written alongside the Java labs but were never
> executed: no Redis server (or Docker daemon) was available when this lab was built.
> Treat them as a reviewed draft. If something misbehaves, the Java implementation in
> `../solution/RateLimiters.java` is the tested reference for the intended semantics,
> and fixing the Lua is part of the exercise.

## Files
| File | Algorithm | Return value |
|---|---|---|
| `tokenbucket.lua` | token bucket (HASH with `tokens`, `ts`) | `{allowed, tokensLeft, retryAfterMs}` |
| `sliding_window_counter.lua` | sliding window counter (two INCR counters) | `{allowed, estimateBefore}` |
| `try.sh` | fires 30 requests at the token bucket via `redis-cli --eval` | |

## Why a Lua script?
Read-modify-write from the app (`HMGET`, compute, `HSET`) races: two app nodes read the same
token count and both spend it. Redis runs a script atomically on its single thread, so
the whole check-and-decrement is one step. No locks, one round trip.

## Try it (needs Redis 6+)
```bash
docker run -d --name redis -p 6379:6379 redis:7-alpine   # or brew install redis
./try.sh            # expect ~10 allowed immediately, then roughly 5/s
```
Expected shape of the output: the first 10 lines start with `1`, then mostly `0` with a `1`
about every 200 ms. Run it twice quickly to see the bucket carry over.

Direct invocation:
```bash
redis-cli --eval tokenbucket.lua rl:user42 , 10 5 $(date +%s000) 1
redis-cli --eval sliding_window_counter.lua rl:user42 , 100 60000 $(date +%s000)
```
(`--eval` syntax: KEYS, then a lone comma, then ARGV.)

## Things to think about (interview material)
1. **Clock source.** The scripts take `now_ms` from the caller, which is easy to test but lets
   skewed app clocks disagree. Safer: call `redis.call('TIME')` inside the script (Redis >= 5
   allows non-deterministic commands in scripts with effects replication; in Redis < 5 you
   must call `redis.replicate_commands()` first). Try switching and note the trade-off.
2. **Fail-open vs fail-closed** when Redis is down: usually fail-open with a coarse local limiter.
3. **Cluster**: every key a script touches must be in the same slot. The sliding-window script
   builds `prefix:<idx>` keys inside the script, so use a hash tag like `{user:42}` in the prefix.
   (Strictly, undeclared keys violate the scripting contract; the clean fix is to pass both
   window keys in `KEYS`, computed by the caller.)
4. **Memory**: `PEXPIRE` on every call keeps idle users from leaking keys.
5. **Hot key**: one abusive client key hits one shard; local pre-limiting protects Redis.
6. **Spring**: wire it with `RedisScript.of(new ClassPathResource("tokenbucket.lua"), List.class)`;
   the Lua array comes back as `List<Long>`.

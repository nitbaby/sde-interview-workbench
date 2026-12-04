# Day 5: Scatter-gather with CompletableFuture

**Goal:** call three slow services in parallel with a per-call timeout and graceful fallback, and prove it is faster than sequential.

Run: `java ScatterGather.java` (JDK 21, ~1 s).

## Tasks
1. Implement `withFallback`: `orTimeout` then `exceptionally`. Why does one handler cover both the timeout and the `IllegalStateException`?
2. Implement `gather` with `allOf` + `thenApply`, without blocking inside the method.
3. Run and confirm elapsed time (~500 ms) is far below the 1400 ms sequential sum.
4. Stretch: swap `exceptionally` for `handle` and log the cause. Change `POOL` to `ForkJoinPool.commonPool()` (the default for `supplyAsync`) and discuss why blocking calls there are dangerous.
5. Stretch: rewrite with `thenCombine` for flights + hotels only.

## What you should observe
Starter: `gather` returns an empty list and `withFallback` is a no-op, so 3 checks FAIL (exit 1). Solution: 5 PASS; results `[flights ok, hotels fallback, cars fallback]` in about 500 ms.

Reference: `solution/ScatterGather.java`.

## Say aloud
"`thenApply` vs `thenCompose` vs `thenCombine`? Why supply your own executor? What does `orTimeout` NOT do to the underlying task?" (It does not cancel it; the sleeping call keeps running.)

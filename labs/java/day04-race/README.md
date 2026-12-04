# Day 4: Lost-update race

**Goal:** reproduce a lost update, then compare the fixes by correctness and speed.

Run: `java Race.java` (JDK 21; ~1-3 s). 8 threads x 250,000 increments on each counter flavour.

## Tasks
1. Before running, predict the result for `plain`, `volatile`, `synchronized`, `AtomicInteger`, `LongAdder`.
2. Run it 3 times. Which results change between runs?
3. Why is `volatile` still wrong? (`vol++` = read, add, write: two threads can read the same value.)
4. Fix the `ReentrantLock` counter (TODO in `main`) with `lock()` / `try` / `finally unlock()`.
5. Stretch: raise `THREADS` and watch `AtomicInteger` vs `LongAdder`. Why does `LongAdder` win under contention (striped cells, summed on read)?

## What you should observe
- `plain` and `volatile` lose hundreds of thousands of updates and the totals differ every run.
- `synchronized`, `AtomicInteger`, `LongAdder` are exact. Timings vary by machine; `LongAdder` is usually fastest under contention.
- Starter: the `ReentrantLock` line FAILs (exit 1) until fixed. Solution: all 4 asserted rows PASS.

Reference: `solution/Race.java`.

## Say aloud
"What do `volatile`, `synchronized` and `Atomic*` each guarantee? When would you pick `LongAdder` over `AtomicLong`?"

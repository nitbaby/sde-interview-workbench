# Day 5: Virtual threads vs a fixed pool

**Goal:** measure why virtual threads win for blocking I/O and know their caveats.

Run: `java VirtualThreadBench.java` (JDK 21; ~2-3 s with defaults). Optional args: `tasks sleepMs poolSize`, e.g. `java VirtualThreadBench.java 10000 200 200` (~10 s for the pool phase).

This is an experiment: it runs as-is (no TODOs, so no `solution/`).

## Tasks
1. Predict both timings from `tasks / poolSize * sleepMs` before running.
2. Run it. Compare with theory.
3. Set `poolSize` to 20, then to 2000. Where does the platform pool stop being the bottleneck, and what does 2000 platform threads cost in memory?
4. Replace `Thread.sleep` with a CPU loop (e.g. sum 50M ints). Does virtual still win? Why not?
5. Stretch: wrap the sleep in `synchronized (lock)` and run on 21. Why does that serialise carriers (pinning)? What do you use instead (`ReentrantLock`)?

## What you should observe
Pool ~2 s (10 waves of 200 ms), virtual ~0.2-0.5 s, speedup roughly 5-10x, final line `PASS`. Numbers vary by machine.

## Say aloud
"When do virtual threads help and when don't they? Why should you not pool them?"

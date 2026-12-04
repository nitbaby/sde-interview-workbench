# Day 6: Leak hunt

**Goal:** see a leak as steadily rising post-GC heap, find the root, and fix it with a bounded cache.

Run (bounded, safe, no crash): `java -Xmx64m Leak.java`
Other modes: `--iterations N`, `--kb N`, `--mode leak|fixed|both`, `--oom` (unbounded, the lesson's crash version).

## Tasks
1. Run `java -Xmx64m Leak.java --mode leak`. Watch `used` grow by ~20 MB per step even though `System.gc()` runs each time. Why can't GC reclaim it?
2. Implement `removeEldestEntry` in `BoundedCache` (TODO). Run the default (`both`): phase 2 stays flat.
3. Crash version: `java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./leak.hprof -Xlog:gc*:file=gc.log Leak.java --oom`. Read `gc.log` (full GCs reclaiming less and less) and open `leak.hprof` in VisualVM or Eclipse MAT; find `Leak.CACHE` in the Dominator Tree.
4. While `--oom` runs: `jcmd <pid> GC.heap_info` and `jcmd <pid> GC.class_histogram | head` (find the PID with `jps -l` or `pgrep -f Leak`).
5. Discuss: bounded cache vs `WeakHashMap`/soft references vs Caffeine `maximumSize`. When is each right?

## What you should observe
- Phase 1 used memory climbs roughly 6, 12, 18, 24, 30 MB above baseline. "leak: retained >= 80%" PASSes.
- Starter phase 2 looks identical to phase 1 (no eviction) so the three `fixed` checks FAIL, exit 1. After your fix the size is 20 and retained memory is ~2 MB: ALL CHECKS PASSED.

Reference: `solution/Leak.java`.

## Say aloud
"The service is OOM-ing: walk me through diagnosis." (metrics, thread dump, `GC.class_histogram`, heap dump + dominator tree, fix, alert)

---
{
  "day": 6, "week": 1,
  "title": "JVM internals, GC tuning & binary search",
  "summary": "Memory model, class loading, garbage collectors, and how to diagnose a leak or latency spike. Binary search on answer space.",
  "quiz": "java",
  "labs": [
    {"label": "Memory-leak hunt", "path": "labs/java/day06-memory-leak"},
    {"label": "Koko Eating Bananas", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Java 21 Garbage Collection Tuning Guide", "url": "https://docs.oracle.com/en/java/javase/21/gctuning/", "kind": "docs"},
    {"label": "Eclipse Memory Analyzer (MAT)", "url": "https://eclipse.dev/mat/", "kind": "tool"},
    {"label": "JVM Anatomy Quarks (Shipilev)", "url": "https://shipilev.net/jvm/anatomy-quarks/", "kind": "article"},
    {"label": "Binary search on the answer (cp-algorithms)", "url": "https://cp-algorithms.com/num_methods/binary_search.html", "kind": "article"}
  ],
  "tasks": [
    { "title": "JVM architecture: heap/stack/metaspace, class loading, JIT, escape analysis", "track": "java", "type": "learn", "minutes": 40 },
    { "title": "Garbage collectors: G1 vs ZGC vs Parallel; reading GC logs", "track": "java", "type": "learn", "minutes": 30 },
    { "title": "Lab: create a memory leak, observe with jcmd/VisualVM, find the culprit in a heap dump", "track": "java", "type": "hands-on", "minutes": 60 },
    { "title": "Binary search + on answer space: Search Rotated Array, Koko Eating Bananas, Capacity to Ship Packages", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Koko Eating Bananas", "url": "https://leetcode.com/problems/koko-eating-bananas/" }] }
  ]
}
---
## JVM map
| Area | Holds | Typical error |
|---|---|---|
| Heap (young: eden + survivors, old) | objects | `OutOfMemoryError: Java heap space` |
| Thread stacks | frames, locals | `StackOverflowError` |
| Metaspace | class metadata (native memory) | `OutOfMemoryError: Metaspace` (classloader leaks) |
| Code cache | JIT-compiled code | |
| Direct buffers | NIO off-heap | `OutOfMemoryError: Direct buffer memory` |

**JIT**: tiered compilation (interpreter, C1, C2). Hot methods get inlined; escape analysis can stack-allocate or scalar-replace objects that don't escape. Warm-up is why micro-benchmarks need JMH.

## Garbage collection cheat sheet
- **G1** (default since 9): region-based, mixed collections, pause-time target `-XX:MaxGCPauseMillis`. Good general choice.
- **ZGC / Shenandoah**: concurrent, sub-ms pauses, huge heaps. Pick for strict latency.
- **Parallel**: throughput-oriented batch jobs.
- Containers: use `-XX:MaxRAMPercentage=75` rather than fixed `-Xmx`; the JVM is container-aware (JDK 10+).

## Lab: leak hunt
```java
import java.util.*;

public class Leak {
    static final Map<String, byte[]> CACHE = new HashMap<>();   // never evicted
    public static void main(String[] args) throws Exception {
        int i = 0;
        while (true) {
            CACHE.put("key-" + i++, new byte[100 * 1024]);
            Thread.sleep(5);
        }
    }
}
```
```bash
javac Leak.java
java -Xmx256m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./leak.hprof -Xlog:gc*:file=gc.log Leak &
jcmd $(jps | grep Leak | cut -d' ' -f1) GC.heap_info     # run a few times: old gen keeps growing
```
1. Watch `gc.log`: full GCs reclaiming less and less memory is the leak signature.
2. After the OOM, open `leak.hprof` in VisualVM or Eclipse MAT. Use *Dominator tree* to find `Leak.CACHE`.
3. Fix with a bounded cache (Caffeine with `maximumSize`) or `WeakHashMap`/soft refs where appropriate. Explain which and why.

**Interview script for "the service is slow / OOM'ing"**: check metrics (heap, GC pause, thread count) → thread dump (`jstack`) for blocked threads → heap histogram (`jcmd GC.class_histogram`) → heap dump + dominator tree → fix → add an alert.

## DSA: binary search
Two flavours: find a value in sorted data, and **find the smallest x where `feasible(x)` is true** (monotonic predicate).
```java
int minEatingSpeed(int[] piles, int h) {
    int lo = 1, hi = Arrays.stream(piles).max().getAsInt();
    while (lo < hi) {
        int mid = lo + (hi - lo) / 2;                 // avoid overflow
        long hours = 0;
        for (int p : piles) hours += (p + mid - 1) / mid;
        if (hours <= h) hi = mid;                     // mid works: try smaller
        else lo = mid + 1;
    }
    return lo;
}
```
Pin down the loop invariant (`lo < hi` with `hi = mid`) vs (`lo <= hi` with `hi = mid - 1`). Pick one style and stick to it.

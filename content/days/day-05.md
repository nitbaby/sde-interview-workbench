---
{
  "day": 5, "week": 1,
  "title": "Concurrency II: CompletableFuture, virtual threads & linked lists",
  "summary": "Compose async work, understand Java 21 virtual threads and when they help, and conquer linked-list pointer problems.",
  "quiz": "java",
  "labs": [
    {"label": "Scatter-gather with CompletableFuture", "path": "labs/java/day05-scatter-gather"},
    {"label": "Virtual threads vs fixed pool", "path": "labs/java/day05-virtual-threads"},
    {"label": "Linked-list problems", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "CompletableFuture Javadoc", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CompletableFuture.html", "kind": "docs"},
    {"label": "Oracle guide: Virtual Threads", "url": "https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html", "kind": "docs"},
    {"label": "JEP 444: Virtual Threads", "url": "https://openjdk.org/jeps/444", "kind": "docs"},
    {"label": "Floyd's cycle detection (explained)", "url": "https://en.wikipedia.org/wiki/Cycle_detection", "kind": "article"}
  ],
  "tasks": [
    { "title": "CompletableFuture: thenApply/thenCompose/allOf/exceptionally, timeouts", "track": "java", "type": "learn", "minutes": 35 },
    { "title": "Lab: aggregate 3 slow 'supplier' calls in parallel with timeout and fallback", "track": "java", "type": "hands-on", "minutes": 45 },
    { "title": "Virtual threads (Project Loom) and structured concurrency: benchmark 10k blocking tasks", "track": "java", "type": "hands-on", "minutes": 40 },
    { "title": "Linked lists: Reverse List, Detect Cycle, Merge Two Sorted, Remove Nth From End", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Linked List Cycle II", "url": "https://leetcode.com/problems/linked-list-cycle-ii/" }] }
  ]
}
---
## CompletableFuture mental model
- `thenApply` = map, `thenCompose` = flatMap (use when the next step returns a future), `thenCombine` = zip two futures.
- Always supply your **own executor** for blocking work; the default is the common ForkJoinPool.
- Don't call `.join()`/`.get()` in the middle of a chain.

## Lab: scatter-gather with timeout + fallback
This mirrors a real "search trips" endpoint that calls flights, hotels, cars.
```java
import java.util.concurrent.*;
import java.util.*;

public class ScatterGather {
    static final ExecutorService POOL = Executors.newFixedThreadPool(16);

    static CompletableFuture<String> call(String name, long ms, boolean fail) {
        return CompletableFuture.supplyAsync(() -> {
            try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            if (fail) throw new IllegalStateException(name + " down");
            return name + " ok";
        }, POOL);
    }

    public static void main(String[] args) {
        long t0 = System.currentTimeMillis();
        var flights = call("flights", 300, false).orTimeout(500, TimeUnit.MILLISECONDS).exceptionally(e -> "flights fallback");
        var hotels  = call("hotels", 900, false).orTimeout(500, TimeUnit.MILLISECONDS).exceptionally(e -> "hotels fallback");
        var cars    = call("cars", 100, true).exceptionally(e -> "cars fallback");

        CompletableFuture.allOf(flights, hotels, cars).join();
        System.out.println(List.of(flights.join(), hotels.join(), cars.join()));
        System.out.println("took ~" + (System.currentTimeMillis() - t0) + "ms (expect ~500, not 1300)");
        POOL.shutdown();
    }
}
```
**Extend it**: add a fourth call that returns a `CompletableFuture<Integer>` and combine with `thenCombine`. Then rewrite the same thing with virtual threads and plain blocking code (below). Which reads better?

## Virtual threads (Java 21)
```java
try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
    long t0 = System.nanoTime();
    var futures = new ArrayList<Future<Integer>>();
    for (int i = 0; i < 10_000; i++) futures.add(ex.submit(() -> { Thread.sleep(1000); return 1; }));
    for (var f : futures) f.get();
    System.out.println((System.nanoTime() - t0) / 1_000_000 + " ms");   // ~1-2s
}
```
Now swap in `Executors.newFixedThreadPool(200)`. It takes ~50 s. Why?

**Know the caveats** (common senior question):
- Great for **blocking I/O**, useless for CPU-bound work.
- Don't pool them; create one per task.
- Pinning: blocking inside `synchronized` (before JDK 24) pins the carrier thread; prefer `ReentrantLock`.
- `ThreadLocal` works but gets expensive at millions of threads; consider `ScopedValue`.

## DSA: linked list toolkit
1. **Dummy head** removes edge cases for head deletion/merge.
2. **Fast/slow pointers**: cycle detection (Floyd), middle, k-th from end (gap of k).
3. **Reverse in place**:
```java
ListNode reverse(ListNode head) {
    ListNode prev = null, cur = head;
    while (cur != null) {
        ListNode nxt = cur.next;
        cur.next = prev;
        prev = cur;
        cur = nxt;
    }
    return prev;
}
```
Draw the pointers on paper for 3 nodes before coding; interviewers love watching that.

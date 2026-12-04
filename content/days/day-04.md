---
{
  "day": 4, "week": 1,
  "title": "Concurrency I: threads, JMM, locks & stacks/queues",
  "summary": "Understand visibility, atomicity and ordering. Reproduce a race condition, then fix it three ways.",
  "quiz": "java",
  "labs": [
    {"label": "Lost-update race: five fixes compared", "path": "labs/java/day04-race"},
    {"label": "Deadlock: reproduce, detect, fix", "path": "labs/java/day04-deadlock"},
    {"label": "Daily Temperatures", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "JLS 17: Threads and Locks (memory model)", "url": "https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html", "kind": "docs"},
    {"label": "Java Concurrency in Practice", "url": "https://jcip.net/", "kind": "book"},
    {"label": "Java Memory Model Pragmatics (Shipilev)", "url": "https://shipilev.net/blog/2014/jmm-pragmatics/", "kind": "article"},
    {"label": "java.util.concurrent package summary", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/package-summary.html", "kind": "docs"}
  ],
  "tasks": [
    { "title": "Java Memory Model: happens-before, volatile, synchronized, final-field safety", "track": "java", "type": "learn", "minutes": 45 },
    { "title": "Lab: reproduce a lost-update race, fix with synchronized, AtomicInteger, LongAdder", "track": "java", "type": "hands-on", "minutes": 45 },
    { "title": "Lab: provoke and diagnose a deadlock with jstack", "track": "java", "type": "hands-on", "minutes": 30 },
    { "title": "Stacks and monotonic stack: Valid Parentheses, Daily Temperatures, Largest Rectangle in Histogram", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Daily Temperatures", "url": "https://leetcode.com/problems/daily-temperatures/" }] }
  ]
}
---
## Three problems concurrency solves (and creates)
1. **Atomicity**: `count++` is read-modify-write.
2. **Visibility**: one thread's write may not be seen by another without a happens-before edge.
3. **Ordering**: the compiler/CPU may reorder.

| Tool | Gives you | Does NOT give you |
|---|---|---|
| `volatile` | visibility + ordering for that variable | atomic compound ops |
| `synchronized` | mutual exclusion + visibility | fairness, try-lock, interruptibility |
| `ReentrantLock` | tryLock, timeouts, interruptible, fair mode, multiple `Condition`s | auto-release (use `try/finally`) |
| `Atomic*` / `LongAdder` | lock-free CAS counters | multi-variable invariants |

## Lab 1: lost updates
```java
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class Race {
    static int plain = 0;
    static volatile int vol = 0;
    static final AtomicInteger atomic = new AtomicInteger();
    static final LongAdder adder = new LongAdder();
    static int sync = 0;
    static final Object lock = new Object();

    public static void main(String[] a) throws Exception {
        int threads = 8, per = 100_000;
        ExecutorService ex = Executors.newFixedThreadPool(threads);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) ex.submit(() -> {
            for (int i = 0; i < per; i++) {
                plain++; vol++; atomic.incrementAndGet(); adder.increment();
                synchronized (lock) { sync++; }
            }
            done.countDown();
        });
        done.await(); ex.shutdown();
        System.out.printf("expected %d%nplain %d%nvolatile %d%natomic %d%nadder %d%nsync %d%n",
            threads * per, plain, vol, atomic.get(), adder.sum(), sync);
    }
}
```
Predict the output before running. Why is `volatile` still wrong? Which is fastest under contention and why (hint: `LongAdder` stripes cells)?

## Lab 2: deadlock
```java
Object a = new Object(), b = new Object();
new Thread(() -> { synchronized (a) { sleep(100); synchronized (b) { } } }, "T1").start();
new Thread(() -> { synchronized (b) { sleep(100); synchronized (a) { } } }, "T2").start();
```
Run it, then in another terminal: `jps` then `jstack <pid>`. Find the "Found one Java-level deadlock" section. **Fix** by imposing a global lock order or using `tryLock` with timeout. Note how you'd detect this in production (thread dumps, `ThreadMXBean.findDeadlockedThreads`).

## Executors, correctly
- Never `Executors.newCachedThreadPool()` for unbounded work; use a bounded `ThreadPoolExecutor` with a bounded queue and a rejection policy.
- Size: CPU-bound ≈ cores; I/O-bound ≈ cores × (1 + wait/compute).
- Always `shutdown()`; handle `InterruptedException` by restoring the flag: `Thread.currentThread().interrupt()`.

## DSA: monotonic stack
When you need the "next greater/smaller element", keep a stack whose values are monotonic; each element is pushed/popped once, so O(n).
```java
int[] dailyTemperatures(int[] t) {
    int[] ans = new int[t.length];
    Deque<Integer> st = new ArrayDeque<>();           // indices, temps decreasing
    for (int i = 0; i < t.length; i++) {
        while (!st.isEmpty() && t[st.peek()] < t[i]) {
            int j = st.pop();
            ans[j] = i - j;
        }
        st.push(i);
    }
    return ans;
}
```

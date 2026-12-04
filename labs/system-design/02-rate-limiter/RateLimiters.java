// Day 17/18 lab: in-memory rate limiters with an injectable clock.
//
// Run:  java RateLimiters.java
//
// Implement the two TODOs:
//   1. TokenBucket.tryAcquire       (refill lazily from elapsed time, cap at capacity)
//   2. SlidingWindowCounter.tryAcquire (weighted previous window + current window)
// FixedWindow is provided so you can SEE its 2x boundary burst, then watch the
// sliding-window counter fix it. Both must be safe under concurrent callers.
//
// The Redis/Lua versions of the same algorithms live in ./redis (not verified).

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.LongSupplier;

public class RateLimiters {

    interface Limiter { boolean tryAcquire(String key); }

    /** Fake millisecond clock so tests are deterministic. In production: System::currentTimeMillis. */
    static final class ManualClock implements LongSupplier {
        private final AtomicLong ms = new AtomicLong();
        @Override public long getAsLong() { return ms.get(); }
        void set(long v) { ms.set(v); }
        void advance(long d) { ms.addAndGet(d); }
    }

    // ------------------------------------------------------------------ provided: fixed window
    static final class FixedWindow implements Limiter {
        private final int limit; private final long windowMs; private final LongSupplier clock;
        private record W(long idx, int count) {}
        private final ConcurrentHashMap<String, W> state = new ConcurrentHashMap<>();
        FixedWindow(int limit, long windowMs, LongSupplier clock) { this.limit = limit; this.windowMs = windowMs; this.clock = clock; }
        @Override public boolean tryAcquire(String key) {
            long idx = clock.getAsLong() / windowMs;
            boolean[] ok = {false};
            state.compute(key, (k, w) -> {
                if (w == null || w.idx() != idx) w = new W(idx, 0);
                if (w.count() < limit) { ok[0] = true; return new W(idx, w.count() + 1); }
                return w;
            });
            return ok[0];
        }
    }

    // ------------------------------------------------------------------ TODO 1: token bucket
    static final class TokenBucket implements Limiter {
        private final int capacity; private final double refillPerSec; private final LongSupplier clock;
        private static final class Bucket { double tokens; long lastMs; }
        private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

        TokenBucket(int capacity, double refillPerSec, LongSupplier clock) {
            this.capacity = capacity; this.refillPerSec = refillPerSec; this.clock = clock;
        }

        @Override public boolean tryAcquire(String key) {
            // 1. get-or-create the Bucket for `key` (starts FULL: tokens = capacity, lastMs = now)
            // 2. lock that bucket (synchronized) so check-then-act is atomic
            // 3. tokens = min(capacity, tokens + elapsedSeconds * refillPerSec); lastMs = now
            // 4. if tokens >= 1: consume one and return true, else false
            throw new UnsupportedOperationException("TokenBucket.tryAcquire");
        }
    }

    // ------------------------------------------------------------------ TODO 2: sliding window counter
    static final class SlidingWindowCounter implements Limiter {
        private final int limit; private final long windowMs; private final LongSupplier clock;
        private static final class S { long idx = Long.MIN_VALUE; int prev; int cur; }
        private final ConcurrentHashMap<String, S> state = new ConcurrentHashMap<>();

        SlidingWindowCounter(int limit, long windowMs, LongSupplier clock) {
            this.limit = limit; this.windowMs = windowMs; this.clock = clock;
        }

        @Override public boolean tryAcquire(String key) {
            // Keep per key: current window index, count in previous window, count in current window.
            // 1. idx = now / windowMs. If idx == stored+1 -> prev = cur, cur = 0. If idx > stored+1 -> both 0.
            // 2. elapsedFrac = (now % windowMs) / windowMs
            // 3. estimate = prev * (1 - elapsedFrac) + cur
            // 4. if estimate + 1 <= limit: cur++ and return true, else false. Guard with synchronized.
            throw new UnsupportedOperationException("SlidingWindowCounter.tryAcquire");
        }
    }

    // ------------------------------------------------------------------ self-checks
    interface Body { void run() throws Exception; }
    static int failed = 0;
    static void check(String name, Body b) {
        try { b.run(); System.out.println("PASS  " + name); }
        catch (UnsupportedOperationException e) { failed++; System.out.println("FAIL  " + name + "  (TODO: " + e.getMessage() + ")"); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + name + "  -> " + t); }
    }
    static void eq(Object expected, Object actual, String what) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(what + ": expected " + expected + " but was " + actual);
    }
    static int burst(Limiter l, String key, int n) { int ok = 0; for (int i = 0; i < n; i++) if (l.tryAcquire(key)) ok++; return ok; }

    static int concurrentAllowed(Limiter l, int threads, int attemptsEach) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger allowed = new AtomicInteger();
        List<Future<?>> fs = new ArrayList<>();
        for (int t = 0; t < threads; t++) fs.add(ex.submit(() -> {
            go.await();
            for (int i = 0; i < attemptsEach; i++) if (l.tryAcquire("shared")) allowed.incrementAndGet();
            return null;
        }));
        go.countDown();
        for (Future<?> f : fs) f.get(30, TimeUnit.SECONDS);
        ex.shutdownNow();
        return allowed.get();
    }

    public static void main(String[] args) {
        // ---- the problem: fixed window lets 2x the limit through around the boundary (provided, should PASS)
        check("DEMO fixed window: 10 at t=999ms + 10 at t=1000ms are ALL allowed (2x burst)", () -> {
            ManualClock c = new ManualClock(); Limiter fw = new FixedWindow(10, 1000, c);
            c.set(999);  int a = burst(fw, "u", 10);
            c.set(1000); int b = burst(fw, "u", 10);
            System.out.println("      fixed window allowed " + (a + b) + " requests within 1 ms (limit says 10/s)");
            eq(20, a + b, "fixed window boundary burst");
        });

        // ---- token bucket
        check("token bucket: burst up to capacity then reject", () -> {
            Limiter tb = new TokenBucket(10, 5, new ManualClock());
            eq(10, burst(tb, "u", 15), "allowed out of 15 at t=0");
        });
        check("token bucket: refills at rate/sec (1s -> 5 tokens, 200ms -> 1 token)", () -> {
            ManualClock c = new ManualClock(); Limiter tb = new TokenBucket(10, 5, c);
            burst(tb, "u", 10);
            c.advance(1000); eq(5, burst(tb, "u", 10), "after 1s");
            c.advance(200);  eq(1, burst(tb, "u", 10), "after +200ms");
        });
        check("token bucket: never accumulates beyond capacity", () -> {
            ManualClock c = new ManualClock(); Limiter tb = new TokenBucket(10, 5, c);
            burst(tb, "u", 10);
            c.advance(3_600_000);
            eq(10, burst(tb, "u", 50), "after 1h idle");
        });
        check("token bucket: keys are independent", () -> {
            Limiter tb = new TokenBucket(3, 1, new ManualClock());
            eq(3, burst(tb, "a", 10), "a"); eq(3, burst(tb, "b", 10), "b");
        });
        check("token bucket: 32 threads x 500 tries, capacity 100 -> exactly 100 allowed", () ->
                eq(100, concurrentAllowed(new TokenBucket(100, 10, new ManualClock()), 32, 500), "allowed"));

        // ---- sliding window counter
        check("sliding window: allows `limit` per window then rejects", () -> {
            Limiter sw = new SlidingWindowCounter(10, 1000, new ManualClock());
            eq(10, burst(sw, "u", 25), "allowed out of 25 at t=0");
        });
        check("sliding window: boundary double-burst is blocked (10 at t=999, then 0 at t=1000)", () -> {
            ManualClock c = new ManualClock(); Limiter sw = new SlidingWindowCounter(10, 1000, c);
            c.set(999);  int a = burst(sw, "u", 10);
            c.set(1000); int b = burst(sw, "u", 10);
            System.out.println("      sliding window allowed " + a + " then " + b + " (fixed window allowed 10 then 10)");
            eq(10, a, "first burst"); eq(0, b, "second burst at boundary");
        });
        check("sliding window: capacity frees up gradually (t=1500 -> 5 allowed)", () -> {
            ManualClock c = new ManualClock(); Limiter sw = new SlidingWindowCounter(10, 1000, c);
            c.set(999); burst(sw, "u", 10);
            c.set(1500); eq(5, burst(sw, "u", 10), "allowed at t=1500");
        });
        check("sliding window: fully recovers after 2 idle windows", () -> {
            ManualClock c = new ManualClock(); Limiter sw = new SlidingWindowCounter(10, 1000, c);
            burst(sw, "u", 10); c.set(5000);
            eq(10, burst(sw, "u", 10), "allowed after idle");
        });
        check("sliding window: 32 threads x 500 tries, limit 100 -> exactly 100 allowed", () ->
                eq(100, concurrentAllowed(new SlidingWindowCounter(100, 1000, new ManualClock()), 32, 500), "allowed"));

        System.out.println(failed == 0 ? "\nALL CHECKS PASSED" : "\n" + failed + " CHECK(S) FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}

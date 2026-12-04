// Day 17 lab: cache stampede (thundering herd) and single-flight.
//
// Run:  java StampedeLab.java
//
// A hot key expires and 200 threads ask for it at the same moment. The starter's
// cache lets ALL of them call the (slow) loader: 200 database hits for one value.
// Make TtlCache.get a *single-flight*: the first caller loads, everyone else waits
// for that same result. Suggested tool: ConcurrentHashMap<K, CompletableFuture<V>>.
//
// Things the checks insist on:
//   - loader runs exactly once per expiry, even with 200 racing threads
//   - if the loader FAILS, waiters see the failure and the next call retries (do not cache the failure)
//   - different keys must not block each other (no global lock around the loader)

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.*;

public class StampedeLab {

    static final class ManualClock implements LongSupplier {
        private final AtomicLong ms = new AtomicLong();
        @Override public long getAsLong() { return ms.get(); }
        void advance(long d) { ms.addAndGet(d); }
    }

    static final class TtlCache<K, V> {
        private record Entry<V>(V value, long expiresAtMs) {}
        private final ConcurrentHashMap<K, Entry<V>> map = new ConcurrentHashMap<>();
        private final ConcurrentHashMap<K, CompletableFuture<V>> inflight = new ConcurrentHashMap<>();
        private final long ttlMs; private final LongSupplier clock;

        TtlCache(long ttlMs, LongSupplier clock) { this.ttlMs = ttlMs; this.clock = clock; }

        private V fresh(K key) {
            Entry<V> e = map.get(key);
            return (e != null && e.expiresAtMs() > clock.getAsLong()) ? e.value() : null;
        }

        /** Cache-aside read. `loader` is the expensive call (database, downstream service). */
        V get(K key, Function<K, V> loader) {
            V hit = fresh(key);
            if (hit != null) return hit;

            CompletableFuture<V> mine = new CompletableFuture<>();
            CompletableFuture<V> existing = inflight.putIfAbsent(key, mine);   // atomic: exactly one caller wins
            if (existing != null) return await(existing);                      // follower: wait for the leader

            try {                                                              // leader
                V again = fresh(key);                                          // a previous leader may have just finished
                V value = again != null ? again : loader.apply(key);
                if (again == null) map.put(key, new Entry<>(value, clock.getAsLong() + ttlMs));
                mine.complete(value);
                return value;
            } catch (Throwable t) {
                mine.completeExceptionally(t);                                 // followers fail too; nothing is cached
                throw t;
            } finally {
                inflight.remove(key, mine);                                    // AFTER cache.put, so latecomers hit the cache
            }
        }

        private static <T> T await(CompletableFuture<T> f) {
            try { return f.join(); }
            catch (CompletionException e) {                                    // unwrap so callers see the loader's exception
                if (e.getCause() instanceof RuntimeException re) throw re;
                if (e.getCause() instanceof Error er) throw er;
                throw e;
            }
        }
    }

    // ------------------------------------------------------------------ simulation helpers
    static final class SlowLoader implements Function<String, String> {
        final AtomicInteger calls = new AtomicInteger();
        final long sleepMs; volatile boolean failNext;
        SlowLoader(long sleepMs) { this.sleepMs = sleepMs; }
        @Override public String apply(String key) {
            int n = calls.incrementAndGet();
            try { Thread.sleep(sleepMs); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            if (failNext) throw new IllegalStateException("db down");
            return key + "@v" + n;
        }
    }

    /** `threads` callers released at the same instant. Returns each caller's result or the exception it got. */
    static List<Object> stampede(TtlCache<String, String> cache, String key, Function<String, String> loader, int threads) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads), go = new CountDownLatch(1);
        List<Future<Object>> fs = new ArrayList<>();
        for (int i = 0; i < threads; i++) fs.add(ex.submit(() -> {
            ready.countDown(); go.await();
            try { return cache.get(key, loader); } catch (RuntimeException e) { return e; }
        }));
        ready.await(); go.countDown();
        List<Object> out = new ArrayList<>();
        for (Future<Object> f : fs) out.add(f.get(30, TimeUnit.SECONDS));
        ex.shutdownNow();
        return out;
    }

    // ------------------------------------------------------------------ self-checks
    interface Body { void run() throws Exception; }
    static int failed = 0;
    static void check(String name, Body b) {
        try { b.run(); System.out.println("PASS  " + name); }
        catch (Throwable t) { failed++; System.out.println("FAIL  " + name + "  -> " + t.getMessage()); }
    }
    static void eq(Object e, Object a, String what) { if (!Objects.equals(e, a)) throw new AssertionError(what + ": expected " + e + " but was " + a); }

    public static void main(String[] args) {
        check("hot key expires, 200 threads race -> loader runs exactly once", () -> {
            ManualClock clock = new ManualClock(); TtlCache<String, String> cache = new TtlCache<>(60_000, clock);
            SlowLoader loader = new SlowLoader(100);
            List<Object> results = stampede(cache, "trip:42", loader, 200);
            System.out.println("      loader calls for 200 concurrent misses: " + loader.calls.get() + "   (goal: 1)");
            eq(1, loader.calls.get(), "loader calls");
            eq(1, new HashSet<>(results).size(), "distinct results seen by the 200 callers");
        });

        check("fresh entry is served from cache without calling the loader", () -> {
            ManualClock clock = new ManualClock(); TtlCache<String, String> cache = new TtlCache<>(60_000, clock);
            SlowLoader loader = new SlowLoader(5);
            cache.get("k", loader); clock.advance(59_000); cache.get("k", loader); cache.get("k", loader);
            eq(1, loader.calls.get(), "loader calls");
        });

        check("second expiry -> exactly one more load (not 200 more)", () -> {
            ManualClock clock = new ManualClock(); TtlCache<String, String> cache = new TtlCache<>(60_000, clock);
            SlowLoader loader = new SlowLoader(50);
            stampede(cache, "k", loader, 100);
            clock.advance(61_000);
            stampede(cache, "k", loader, 100);
            eq(2, loader.calls.get(), "loader calls over two expiries");
        });

        check("loader failure reaches all waiters, is not cached, and the next call retries", () -> {
            ManualClock clock = new ManualClock(); TtlCache<String, String> cache = new TtlCache<>(60_000, clock);
            SlowLoader loader = new SlowLoader(100); loader.failNext = true;
            List<Object> results = stampede(cache, "k", loader, 50);
            eq(1, loader.calls.get(), "loader calls during the failing stampede");
            for (Object r : results) if (!(r instanceof IllegalStateException)) throw new AssertionError("expected the loader's IllegalStateException but got " + r);
            loader.failNext = false;
            String v = cache.get("k", loader);
            eq(2, loader.calls.get(), "loader calls after retry"); eq("k@v2", v, "value after recovery");
        });

        check("different keys load in parallel (8 keys x 200 ms finish well under 8 x 200 ms)", () -> {
            ManualClock clock = new ManualClock(); TtlCache<String, String> cache = new TtlCache<>(60_000, clock);
            SlowLoader loader = new SlowLoader(200);
            long t0 = System.nanoTime();
            ExecutorService ex = Executors.newFixedThreadPool(8);
            List<Future<String>> fs = new ArrayList<>();
            for (int i = 0; i < 8; i++) { final String k = "key" + i; fs.add(ex.submit(() -> cache.get(k, loader))); }
            for (Future<String> f : fs) f.get(10, TimeUnit.SECONDS);
            ex.shutdownNow();
            long ms = (System.nanoTime() - t0) / 1_000_000;
            System.out.println("      8 distinct keys loaded in " + ms + " ms");
            eq(8, loader.calls.get(), "one load per key");
            if (ms > 1000) throw new AssertionError("took " + ms + " ms: keys are being serialised behind one lock");
        });

        System.out.println(failed == 0 ? "\nALL CHECKS PASSED" : "\n" + failed + " CHECK(S) FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}

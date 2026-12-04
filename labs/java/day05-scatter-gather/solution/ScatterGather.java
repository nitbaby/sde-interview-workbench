import java.util.*;
import java.util.concurrent.*;

/**
 * Day 5 SOLUTION: scatter-gather with CompletableFuture, per-call timeout and fallback.
 * Run:  java ScatterGather.java      (exit code 0 = all checks pass)
 *
 * Mirrors a "search trips" endpoint calling flights (300ms), hotels (900ms, too slow) and cars (200ms, down).
 * Sequential cost = 1400ms. A correct parallel version with a 500ms timeout finishes in ~500ms.
 */
public class ScatterGather {
    static final ExecutorService POOL = Executors.newFixedThreadPool(16);   // own executor for blocking work

    static CompletableFuture<String> call(String name, long ms, boolean fail) {
        return CompletableFuture.supplyAsync(() -> {
            try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            if (fail) throw new IllegalStateException(name + " down");
            return name + " ok";
        }, POOL);
    }

    /**
     * TODO 1: return a future that completes with `cf`'s value, or with `fallback` if `cf`
     * times out after timeoutMs OR fails with any exception. Never throws. (orTimeout + exceptionally)
     */
    static CompletableFuture<String> withFallback(CompletableFuture<String> cf, long timeoutMs, String fallback) {
        return cf.orTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                 .exceptionally(e -> fallback);          // TimeoutException and IllegalStateException both land here
    }

    /**
     * TODO 2: wait for all futures and return their results IN ORDER. Use CompletableFuture.allOf(...)
     * then thenApply(v -> ...join() each...). join() is fine here: all are already complete.
     * Return the future itself, do NOT block inside this method.
     */
    static CompletableFuture<List<String>> gather(List<CompletableFuture<String>> futures) {
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
            .thenApply(v -> futures.stream().map(CompletableFuture::join).toList());
    }

    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        try {
            long t0 = System.nanoTime();
            var flights = withFallback(call("flights", 300, false), 500, "flights fallback");
            var hotels  = withFallback(call("hotels", 900, false), 500, "hotels fallback");     // times out
            var cars    = withFallback(call("cars", 200, true), 500, "cars fallback");          // fails fast
            List<String> results = gather(List.of(flights, hotels, cars)).get(5, TimeUnit.SECONDS);
            long ms = (System.nanoTime() - t0) / 1_000_000;

            System.out.println("results = " + results + "  in " + ms + " ms");
            check("results in call order with fallbacks",
                  results.equals(List.of("flights ok", "hotels fallback", "cars fallback")));
            check("total time < sum of latencies (1400 ms): calls ran in parallel", ms < 1400);
            check("total time bounded by the 500 ms timeout (< 800 ms)", ms < 800);
            check("total time >= 450 ms (hotels really waited for its timeout)", ms >= 450);

            long t1 = System.nanoTime();
            var fast = gather(List.of(withFallback(call("a", 100, false), 500, "x"),
                                      withFallback(call("b", 150, false), 500, "y"))).get(5, TimeUnit.SECONDS);
            long ms2 = (System.nanoTime() - t1) / 1_000_000;
            check("all healthy: no fallbacks, ~max latency not sum", fast.equals(List.of("a ok", "b ok")) && ms2 < 240);
        } catch (Throwable t) {
            check("scenario ran without throwing (got " + t + ")", false);
        } finally {
            POOL.shutdownNow();                      // interrupt the still-sleeping hotels call
        }
        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

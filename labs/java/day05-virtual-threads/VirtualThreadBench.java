import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/**
 * Day 5 lab: virtual threads vs a fixed platform-thread pool on BLOCKING tasks.
 * Run:  java VirtualThreadBench.java                      defaults: 2000 tasks, 200 ms sleep, pool of 200
 *       java VirtualThreadBench.java 10000 200 200        args: tasks sleepMs poolSize   (10k tasks => ~10 s on the pool)
 *
 * Expected: pool time ~ tasks/poolSize * sleepMs (about 2 s); virtual ~ sleepMs (about 0.2-0.4 s).
 * Exit code 0 if virtual threads were at least 3x faster, 1 otherwise.
 */
public class VirtualThreadBench {

    static long timeMs(ExecutorService ex, int tasks, long sleepMs) throws Exception {
        long t0 = System.nanoTime();
        try (ex) {                                            // close() waits for all tasks (Java 19+)
            List<Future<Integer>> fs = new ArrayList<>();
            for (int i = 0; i < tasks; i++) {
                fs.add(ex.submit(() -> { Thread.sleep(sleepMs); return 1; }));   // simulated blocking I/O
            }
            for (var f : fs) f.get();
        }
        return (System.nanoTime() - t0) / 1_000_000;
    }

    public static void main(String[] args) throws Exception {
        int tasks = args.length > 0 ? Integer.parseInt(args[0]) : 2_000;
        long sleepMs = args.length > 1 ? Long.parseLong(args[1]) : 200;
        int pool = args.length > 2 ? Integer.parseInt(args[2]) : 200;
        System.out.printf("tasks=%d sleep=%dms pool=%d  (cores=%d)%n", tasks, sleepMs, pool,
            Runtime.getRuntime().availableProcessors());

        long platform = timeMs(Executors.newFixedThreadPool(pool), tasks, sleepMs);
        System.out.printf("fixed pool(%d)        : %6d ms   (theory ~ %d ms)%n", pool, platform,
            (long) Math.ceil((double) tasks / pool) * sleepMs);

        long virtual = timeMs(Executors.newVirtualThreadPerTaskExecutor(), tasks, sleepMs);   // one VT per task, never pooled
        System.out.printf("virtual thread/task   : %6d ms   (theory ~ %d ms)%n", virtual, sleepMs);

        double speedup = (double) platform / Math.max(1, virtual);
        System.out.printf("speedup               : %.1fx%n", speedup);

        // Bonus observation: a virtual thread is cheap and has no name by default.
        Thread vt = Thread.ofVirtual().unstarted(() -> {});
        System.out.println("isVirtual=" + vt.isVirtual() + ", daemon=" + vt.isDaemon() + " (always daemon)");

        boolean ok = speedup >= 3.0;
        System.out.println(ok ? "\nPASS  virtual threads >= 3x faster on blocking work"
                              : "\nFAIL  expected >= 3x speedup (try larger task count)");
        System.exit(ok ? 0 : 1);
    }
}

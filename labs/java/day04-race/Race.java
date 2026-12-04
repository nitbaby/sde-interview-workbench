import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Day 4 lab: lost updates. Compare plain / volatile / synchronized / AtomicInteger / LongAdder / ReentrantLock.
 * Run:  java Race.java       (takes ~1-3 seconds; exit 0 when the CORRECT counters are correct)
 *
 * Predict the output BEFORE running. plain and volatile are expected to lose updates
 * (that is nondeterministic, so it is reported, not asserted).
 */
public class Race {
    static final int THREADS = 8, PER_THREAD = 250_000;
    static final long EXPECTED = (long) THREADS * PER_THREAD;

    static int plain = 0;
    static volatile int vol = 0;               // visibility yes, atomicity NO: vol++ is read-modify-write
    static int sync = 0;
    static final Object LOCK = new Object();
    static final AtomicInteger atomic = new AtomicInteger();
    static final LongAdder adder = new LongAdder();
    static int locked = 0;
    static final ReentrantLock RLOCK = new ReentrantLock();

    /** Runs `body` PER_THREAD times on each of THREADS threads; returns elapsed ms. */
    static long run(Runnable body) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(THREADS);
        CountDownLatch start = new CountDownLatch(1), done = new CountDownLatch(THREADS);
        for (int t = 0; t < THREADS; t++) ex.submit(() -> {
            try { start.await(); } catch (InterruptedException e) { return; }
            for (int i = 0; i < PER_THREAD; i++) body.run();
            done.countDown();
        });
        long t0 = System.nanoTime();
        start.countDown();                      // release all threads together to maximise contention
        done.await();
        long ms = (System.nanoTime() - t0) / 1_000_000;
        ex.shutdown();
        return ms;
    }

    static int failures = 0;
    static void report(String name, long actual, long ms, boolean mustBeExact) {
        boolean exact = actual == EXPECTED;
        String verdict = exact ? "exact" : "LOST " + (EXPECTED - actual) + " updates";
        String status = !mustBeExact ? "INFO  " : exact ? "PASS  " : "FAIL  ";
        if (mustBeExact && !exact) failures++;
        System.out.printf("%s%-14s %9d  (%4d ms)  %s%n", status, name, actual, ms, verdict);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("expected = " + EXPECTED + " (" + THREADS + " threads x " + PER_THREAD + ")\n");

        report("plain int",     runAndGet(() -> plain++, () -> plain), lastMs, false);
        report("volatile int",  runAndGet(() -> vol++, () -> vol), lastMs, false);
        report("synchronized",  runAndGet(() -> { synchronized (LOCK) { sync++; } }, () -> sync), lastMs, true);
        report("AtomicInteger", runAndGet(atomic::incrementAndGet, atomic::get), lastMs, true);
        report("LongAdder",     runAndGet(adder::increment, adder::sum), lastMs, true);

        // TODO: make this counter correct with RLOCK (lock(); try { locked++; } finally { unlock(); }).
        //       Currently it is racy, so the check FAILS until you fix it.
        report("ReentrantLock", runAndGet(() -> locked++, () -> locked), lastMs, true);

        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }

    static long lastMs;
    static long runAndGet(Runnable body, java.util.function.LongSupplier read) throws Exception {
        lastMs = run(body);
        return read.getAsLong();
    }
    static long runAndGet(Runnable body, java.util.function.IntSupplier read) throws Exception {
        return runAndGet(body, (java.util.function.LongSupplier) read::getAsInt);
    }
}

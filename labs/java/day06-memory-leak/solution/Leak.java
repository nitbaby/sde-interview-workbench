import java.util.*;

/**
 * Day 6 SOLUTION: create a memory leak, observe it, fix it with a bounded cache.
 *
 * Run (bounded, no crash, -Xmx64m friendly):
 *   java -Xmx64m Leak.java                      default: 300 iterations x 100 KB, leak phase then fixed phase
 *   java -Xmx64m Leak.java --iterations 500 --kb 50
 *   java -Xmx64m Leak.java --mode leak          only the leaking phase
 *   java -Xmx64m Leak.java --oom                unbounded leak until OutOfMemoryError (the lesson's version)
 *
 * With --oom you can attach tools. Note: with the single-file launcher the class is named Leak,
 * so `jps` shows it as "Leak"/ the launcher; use `jcmd <pid> GC.heap_info` and `jcmd <pid> GC.class_histogram`.
 * Heap dump on crash: java -Xmx64m -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./leak.hprof Leak.java --oom
 * (open in VisualVM / Eclipse MAT, Dominator Tree -> Leak.CACHE).
 */
public class Leak {

    /** BUG: static, unbounded, never evicted. Everything put here is reachable from a GC root forever. */
    static final Map<String, byte[]> CACHE = new HashMap<>();

    /** Fix: a bounded LRU cache (LinkedHashMap, accessOrder = true, removeEldestEntry). */
    static class BoundedCache<K, V> extends LinkedHashMap<K, V> {
        final int cap;
        BoundedCache(int cap) {
            super(16, 0.75f, true);
            this.cap = cap;
        }
        @Override protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            return size() > cap;                                 // evict LRU entry on every over-capacity put
        }
    }

    static long usedMb() {
        System.gc();                                             // best effort; fine for a lab, never in prod code
        Runtime rt = Runtime.getRuntime();
        return (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
    }

    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        int iterations = 300, kb = 100;
        String mode = "both";
        boolean oom = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--iterations" -> iterations = Integer.parseInt(args[++i]);
                case "--kb" -> kb = Integer.parseInt(args[++i]);
                case "--mode" -> mode = args[++i];
                case "--oom" -> oom = true;
                default -> throw new IllegalArgumentException("unknown arg " + args[i]);
            }
        }
        long maxMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        System.out.printf("max heap = %d MB; %d iterations x %d KB = %d MB allocated%n%n",
            maxMb, iterations, kb, (long) iterations * kb / 1024);

        if (oom) {                                               // the lesson's version: runs until the JVM dies
            for (int i = 0; ; i++) {
                CACHE.put("key-" + i, new byte[kb * 1024]);
                if (i % 100 == 0) System.out.println("entries=" + i + " used=" + usedMb() + " MB");
                Thread.sleep(5);
            }
        }

        long baseline = usedMb();
        System.out.println("baseline used = " + baseline + " MB");
        long leaked = 0, retainedFixed = -1;
        int fixedSize = -1;

        if (mode.equals("both") || mode.equals("leak")) {
            System.out.println("\n--- phase 1: LEAK (unbounded static HashMap) ---");
            for (int i = 0; i < iterations; i++) {
                CACHE.put("key-" + i, new byte[kb * 1024]);
                if ((i + 1) % (iterations / 5 == 0 ? 1 : iterations / 5) == 0)
                    System.out.printf("  after %4d puts: used = %3d MB (entries=%d)%n", i + 1, usedMb(), CACHE.size());
            }
            leaked = usedMb() - baseline;
            System.out.println("leaked ~" + leaked + " MB; a GC cannot free it: CACHE still references every array");
            double expectedMb = (double) iterations * kb / 1024;
            check("leak: retained >= 80% of what was allocated", leaked >= expectedMb * 0.8);
            CACHE.clear();                                       // simulate a restart / fix deployed before phase 2
        }

        if (mode.equals("both") || mode.equals("fixed")) {
            System.out.println("\n--- phase 2: FIXED (bounded LRU, cap = 20 entries) ---");
            int cap = 20;
            BoundedCache<String, byte[]> bounded = new BoundedCache<>(cap);
            long base2 = usedMb();
            for (int i = 0; i < iterations; i++) {
                bounded.put("key-" + i, new byte[kb * 1024]);
                if ((i + 1) % (iterations / 5 == 0 ? 1 : iterations / 5) == 0)
                    System.out.printf("  after %4d puts: used = %3d MB (entries=%d)%n", i + 1, usedMb(), bounded.size());
            }
            retainedFixed = usedMb() - base2;
            fixedSize = bounded.size();
            System.out.println("retained ~" + retainedFixed + " MB with cap=" + cap);
            check("fixed: cache size never exceeds cap (size=" + fixedSize + ")", fixedSize <= cap);
            double capMb = (double) cap * kb / 1024;
            check("fixed: retained memory bounded by ~cap x size (<= " + (long) (capMb + 4) + " MB)", retainedFixed <= capMb + 4);
            if (mode.equals("both") && iterations * kb / 1024 >= 15)
                check("fixed retains far less than the leak did", retainedFixed < leaked / 2);
        }

        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

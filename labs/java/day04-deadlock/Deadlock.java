import java.lang.management.*;
import java.util.concurrent.TimeUnit;

/**
 * Day 4 lab: provoke, detect and fix a deadlock.
 *
 * Run:  java Deadlock.java          -> demonstrates the deadlock, detects it, exits 0 (it does NOT hang)
 *       java Deadlock.java --fix    -> same workload with a fix; exits 1 if a deadlock is still detected
 *
 * Worker threads are DAEMONS and main only waits with a join timeout, so the JVM can always exit.
 * Detection uses ThreadMXBean.findDeadlockedThreads(), the same API monitoring agents use.
 * To see it with jstack instead, comment out System.exit and run:  jps ; jstack <pid>
 */
public class Deadlock {
    static final Object A = new Object(), B = new Object();

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static void transfer(Object first, Object second) {
        synchronized (first) {
            sleep(100);                       // widen the window so the interleaving is reliable
            synchronized (second) {
                // critical section touching both resources
            }
        }
    }

    static Thread worker(String name, Runnable r) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        t.start();
        return t;
    }

    public static void main(String[] args) throws Exception {
        boolean fix = args.length > 0 && args[0].equals("--fix");

        Thread t1, t2;
        if (!fix) {
            t1 = worker("T1", () -> transfer(A, B));    // T1 locks A then B
            t2 = worker("T2", () -> transfer(B, A));    // T2 locks B then A  -> circular wait
        } else {
            // TODO (fix): impose ONE global lock order so a cycle is impossible.
            //             Both threads must acquire A before B (e.g. order by a fixed rank / System.identityHashCode).
            t1 = worker("T1", () -> transfer(A, B));
            t2 = worker("T2", () -> transfer(B, A));
        }

        t1.join(TimeUnit.SECONDS.toMillis(2));          // bounded wait: never hang the lab
        t2.join(TimeUnit.SECONDS.toMillis(2));

        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        long[] ids = mx.findDeadlockedThreads();
        boolean deadlocked = ids != null;

        if (deadlocked) {
            System.out.println("Deadlock DETECTED among " + ids.length + " threads:");
            for (ThreadInfo ti : mx.getThreadInfo(ids)) {
                System.out.printf("  %s is BLOCKED on %s held by %s%n",
                    ti.getThreadName(), ti.getLockName(), ti.getLockOwnerName());
            }
        } else {
            System.out.println("No deadlock detected. T1 alive=" + t1.isAlive() + ", T2 alive=" + t2.isAlive());
        }

        if (fix) {
            System.out.println(deadlocked ? "FAIL  fix did not remove the deadlock" : "PASS  both threads finished, no deadlock");
            System.exit(deadlocked ? 1 : 0);
        } else {
            System.out.println(deadlocked ? "PASS  deadlock reproduced and detected (expected in demo mode)"
                                          : "INFO  deadlock did not occur this run (unexpected; re-run)");
            System.exit(0);
        }
    }
}

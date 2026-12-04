import java.lang.reflect.Array;
import java.util.*;
import java.util.concurrent.*;

/**
 * Tiny test harness (no dependencies). Do not edit; your job is the starter file.
 *
 *   T.check("name", expected, () -> new Foo().bar(...));
 *   T.checkWithin("perf", 1000, expected, () -> ...);   // custom timeout in ms
 *   T.done();                                           // prints summary, exits non-zero on failure
 */
public final class T {
    private T() {}

    static final long DEFAULT_TIMEOUT_MS = 2000;
    private static int passed, failed, todo, timeouts;
    private static String problem = "";

    public static void start(String name) {
        problem = name;
        System.out.println("== " + name + " ==");
    }

    public static void check(String name, Object expected, Callable<?> actual) {
        checkWithin(name, DEFAULT_TIMEOUT_MS, expected, actual);
    }

    public static void checkWithin(String name, long timeoutMs, Object expected, Callable<?> actual) {
        if (timeouts >= 2) { // two hangs: stop burning CPU on a runaway thread
            failed++;
            System.out.println("  SKIP " + name + " (aborted after repeated timeouts)");
            return;
        }
        ExecutorService ex = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "test-" + name);
            t.setDaemon(true);
            return t;
        });
        Future<?> f = ex.submit(actual);
        try {
            Object got = f.get(timeoutMs, TimeUnit.MILLISECONDS);
            if (deepEq(expected, got)) {
                passed++;
                System.out.println("  PASS " + name);
            } else {
                failed++;
                System.out.println("  FAIL " + name + "\n       expected: " + show(expected) + "\n       actual:   " + show(got));
            }
        } catch (TimeoutException e) {
            f.cancel(true);
            failed++;
            timeouts++;
            System.out.println("  FAIL " + name + " : TIMEOUT after " + timeoutMs + " ms (infinite loop or too slow?)");
        } catch (ExecutionException e) {
            Throwable c = e.getCause();
            if (isTodo(c)) {
                todo++;
                failed++;
                System.out.println("  FAIL " + name + " : TODO (not implemented yet)");
            } else {
                failed++;
                StackTraceElement[] st = c.getStackTrace();
                String where = st.length > 0 ? " at " + st[0] : "";
                System.out.println("  FAIL " + name + " : threw " + c + where);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            ex.shutdownNow();
        }
    }

    /** Prints the summary and terminates the JVM (kills any runaway test threads). */
    public static void done() {
        int total = passed + failed;
        System.out.println();
        System.out.println("RESULT: " + problem + " passed=" + passed + " total=" + total + " todo=" + todo);
        if (failed == 0) System.out.println("All tests passed. Now compare with solution/ and write down the complexity.");
        System.out.flush();
        Runtime.getRuntime().halt(failed == 0 ? 0 : 1);
    }

    // ---------- helpers for tests ----------

    /** Sorted copy, for answers where order does not matter. */
    public static int[] sorted(int[] a) {
        if (a == null) return null;
        int[] c = a.clone();
        Arrays.sort(c);
        return c;
    }

    /** Canonical form of a list of lists: inner and outer order ignored. */
    public static List<List<String>> canon(Collection<? extends Collection<?>> in) {
        if (in == null) return null;
        List<List<String>> out = new ArrayList<>();
        for (Collection<?> c : in) {
            List<String> inner = new ArrayList<>();
            for (Object o : c) inner.add(String.valueOf(o));
            Collections.sort(inner);
            out.add(inner);
        }
        out.sort(Comparator.comparing(Object::toString));
        return out;
    }

    /** Canonical expected value built from varargs lists, same normalization as canon. */
    public static List<List<String>> canonOf(Object[]... lists) {
        List<List<Object>> in = new ArrayList<>();
        for (Object[] l : lists) in.add(Arrays.asList(l));
        return canon(in);
    }

    // ---------- internals ----------

    private static boolean isTodo(Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause())
            if (c instanceof UnsupportedOperationException && "TODO".equals(c.getMessage())) return true;
        return false;
    }

    static boolean deepEq(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass().isArray() && b.getClass().isArray()) {
            int n = Array.getLength(a);
            if (n != Array.getLength(b)) return false;
            for (int i = 0; i < n; i++) if (!deepEq(Array.get(a, i), Array.get(b, i))) return false;
            return true;
        }
        if (a instanceof List && b instanceof List) {
            List<?> x = (List<?>) a, y = (List<?>) b;
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!deepEq(x.get(i), y.get(i))) return false;
            return true;
        }
        return a.equals(b);
    }

    static String show(Object o) {
        if (o == null) return "null";
        if (o.getClass().isArray()) {
            StringBuilder sb = new StringBuilder("[");
            int n = Array.getLength(o);
            for (int i = 0; i < n; i++) sb.append(i > 0 ? ", " : "").append(show(Array.get(o, i)));
            return sb.append("]").toString();
        }
        if (o instanceof String) return "\"" + o + "\"";
        String s = o.toString();
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}

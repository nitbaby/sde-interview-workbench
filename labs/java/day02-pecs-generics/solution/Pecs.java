import java.util.*;

/**
 * Day 2 SOLUTION: generics, wildcards, PECS (Producer Extends, Consumer Super), type erasure.
 * Run:  java Pecs.java      (exit code 0 = all checks pass)
 */
public class Pecs {

    /** TODO 1: copy every element of src into dst. Signature uses PECS: src produces, dst consumes. */
    static <T> void copy(List<? extends T> src, List<? super T> dst) {
        for (T t : src) dst.add(t);
    }

    /** TODO 2: sum any collection of numbers (Integer, Double, ...) as a double. Use a wildcard. */
    static double sum(Collection<? extends Number> nums) {
        double total = 0;
        for (Number n : nums) total += n.doubleValue();   // reading from '? extends' is fine
        return total;
    }

    /** TODO 3: largest element using a bounded type; works for Integer, String, ... Return null for empty. */
    static <T extends Comparable<? super T>> T max(Collection<? extends T> items) {
        T best = null;
        for (T t : items) if (best == null || t.compareTo(best) > 0) best = t;
        return best;
    }

    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        List<Integer> ints = List.of(1, 2, 3);
        List<Number> numbers = new ArrayList<>();
        List<Object> objects = new ArrayList<>();
        copy(ints, numbers);                       // T inferred as Integer, dst is List<Number>
        copy(ints, objects);
        check("copy Integer -> List<Number>", numbers.equals(List.of(1, 2, 3)));
        check("copy Integer -> List<Object>", objects.size() == 3);

        check("sum of Integers", sum(List.of(1, 2, 3)) == 6.0);
        check("sum of Doubles", Math.abs(sum(List.of(1.5, 2.5)) - 4.0) < 1e-9);
        check("sum of empty is 0", sum(List.of()) == 0.0);

        check("max of Integers", Objects.equals(max(List.of(3, 9, 4)), 9));
        check("max of Strings", Objects.equals(max(List.of("pear", "apple", "zebra")), "zebra"));
        check("max of empty is null", max(List.<Integer>of()) == null);

        // Observations (no TODO): erasure and array covariance
        check("erasure: List<String> and List<Integer> share a runtime class",
              new ArrayList<String>().getClass() == new ArrayList<Integer>().getClass());
        boolean threw = false;
        try { Object[] arr = new String[1]; arr[0] = 1; } catch (ArrayStoreException e) { threw = true; }
        check("arrays are covariant -> ArrayStoreException at RUNTIME", threw);

        // Compile-time only (uncomment to see the errors, then re-comment):
        //   List<Number> n = new ArrayList<Integer>();     // generics are invariant
        //   List<? extends Number> p = ints; p.add(1);     // can't write to a producer

        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

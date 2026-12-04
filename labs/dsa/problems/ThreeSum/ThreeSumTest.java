import java.util.*;

public class ThreeSumTest {
    static Object run(int... in) { return T.canon(new ThreeSum().threeSum(in)); }

    static Object brute(int[] a) {
        Set<List<Integer>> s = new HashSet<>();
        for (int i = 0; i < a.length; i++)
            for (int j = i + 1; j < a.length; j++)
                for (int k = j + 1; k < a.length; k++)
                    if (a[i] + a[j] + a[k] == 0) {
                        List<Integer> t = new ArrayList<>(List.of(a[i], a[j], a[k]));
                        Collections.sort(t);
                        s.add(t);
                    }
        return T.canon(s);
    }

    public static void main(String[] args) {
        T.start("ThreeSum");
        T.check("example 1", T.canonOf(new Integer[]{-1, -1, 2}, new Integer[]{-1, 0, 1}), () -> run(-1, 0, 1, 2, -1, -4));
        T.check("all zeros", T.canonOf(new Integer[]{0, 0, 0}), () -> run(0, 0, 0, 0));
        T.check("too short", T.canonOf(), () -> run(1, 2));
        T.check("empty", T.canonOf(), () -> run());
        T.check("no solution", T.canonOf(), () -> run(1, 2, 3, 4));
        T.check("all negatives", T.canonOf(), () -> run(-5, -4, -3, -2));
        T.check("duplicates collapse", T.canonOf(new Integer[]{-2, 0, 2}, new Integer[]{-2, 1, 1}), () -> run(-2, 0, 0, 2, 2, 1, 1, -2, -2));
        T.check("unsorted input", T.canonOf(new Integer[]{-4, 1, 3}, new Integer[]{-4, 2, 2}), () -> run(3, -4, 2, 1, 2));
        T.check("random vs brute force", brute(rand(1, 14, 8)), () -> run(rand(1, 14, 8)));
        T.check("random vs brute force 2", brute(rand(7, 18, 6)), () -> run(rand(7, 18, 6)));
        T.checkWithin("perf n=3000", 1500, 0, () -> {
            int[] a = new int[3000];
            Random r = new Random(5);
            for (int i = 0; i < a.length; i++) a[i] = 1 + r.nextInt(100_000); // all positive -> none
            return new ThreeSum().threeSum(a).size();
        });
        T.checkWithin("perf many duplicates", 1500, T.canonOf(new Integer[]{-1, 0, 1}, new Integer[]{0, 0, 0}), () -> {
            int[] a = new int[3000];
            for (int i = 0; i < a.length; i++) a[i] = (i % 3) - 1; // -1,0,1 repeated
            return T.canon(new ThreeSum().threeSum(a));
        });
        T.done();
    }

    static int[] rand(long seed, int n, int range) {
        Random r = new Random(seed);
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = r.nextInt(2 * range + 1) - range;
        return a;
    }
}

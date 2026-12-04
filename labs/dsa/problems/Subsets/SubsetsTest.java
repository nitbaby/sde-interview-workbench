import java.util.*;

public class SubsetsTest {
    static Object run(int... n) { return T.canon(new Subsets().subsets(n)); }

    /** Independent reference: bitmask enumeration. */
    static Object brute(int[] n) {
        List<List<Integer>> all = new ArrayList<>();
        for (int mask = 0; mask < (1 << n.length); mask++) {
            List<Integer> s = new ArrayList<>();
            for (int i = 0; i < n.length; i++) if ((mask >> i & 1) == 1) s.add(n[i]);
            all.add(s);
        }
        return T.canon(all);
    }

    public static void main(String[] args) {
        T.start("Subsets");
        T.check("example [1,2,3]", brute(new int[]{1, 2, 3}), () -> run(1, 2, 3));
        T.check("explicit expected for [0]", T.canonOf(new Integer[]{}, new Integer[]{0}), () -> run(0));
        T.check("empty input -> [[]]", T.canonOf(new Integer[]{}), () -> run());
        T.check("two elements", T.canonOf(new Integer[]{}, new Integer[]{1}, new Integer[]{2}, new Integer[]{1, 2}), () -> run(1, 2));
        T.check("negatives", brute(new int[]{-1, 5, -7, 3}), () -> run(-1, 5, -7, 3));
        T.check("count for n=10 is 1024", 1024, () -> new Subsets().subsets(new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10}).size());
        T.check("no duplicate subsets n=8", 256, () -> new HashSet<>(T.canon(new Subsets().subsets(new int[]{1, 2, 3, 4, 5, 6, 7, 8}))).size());
        T.check("each result is a fresh list (not aliased)", true, () -> {
            List<List<Integer>> r = new Subsets().subsets(new int[]{1, 2, 3});
            return new HashSet<>(r.stream().map(System::identityHashCode).toList()).size() == r.size();
        });
        T.checkWithin("perf n=16 (65,536 subsets)", 2000, 65_536, () -> {
            int[] a = new int[16];
            for (int i = 0; i < 16; i++) a[i] = i;
            return new Subsets().subsets(a).size();
        });
        T.done();
    }
}

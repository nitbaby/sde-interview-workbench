import java.util.*;

public class MergeIntervalsTest {
    static int[][] run(int[]... in) { return new MergeIntervals().merge(in); }
    static int[] iv(int a, int b) { return new int[]{a, b}; }

    /** Independent reference: repeatedly merge any overlapping pair until nothing changes. */
    static int[][] brute(int[][] in) {
        List<int[]> l = new ArrayList<>();
        for (int[] x : in) l.add(x.clone());
        boolean changed = true;
        while (changed) {
            changed = false;
            outer:
            for (int i = 0; i < l.size(); i++)
                for (int j = i + 1; j < l.size(); j++)
                    if (l.get(i)[0] <= l.get(j)[1] && l.get(j)[0] <= l.get(i)[1]) {
                        l.get(i)[0] = Math.min(l.get(i)[0], l.get(j)[0]);
                        l.get(i)[1] = Math.max(l.get(i)[1], l.get(j)[1]);
                        l.remove(j);
                        changed = true;
                        break outer;
                    }
        }
        l.sort((a, b) -> Integer.compare(a[0], b[0]));
        return l.toArray(new int[0][]);
    }

    public static void main(String[] args) {
        T.start("MergeIntervals");
        T.check("example 1", new int[][]{{1, 6}, {8, 10}, {15, 18}}, () -> run(iv(1, 3), iv(2, 6), iv(8, 10), iv(15, 18)));
        T.check("touching intervals merge", new int[][]{{1, 5}}, () -> run(iv(1, 4), iv(4, 5)));
        T.check("unsorted input", new int[][]{{1, 10}}, () -> run(iv(8, 10), iv(1, 3), iv(2, 6), iv(5, 9)));
        T.check("contained interval (max of ends)", new int[][]{{1, 10}}, () -> run(iv(1, 10), iv(2, 3), iv(4, 5)));
        T.check("single interval", new int[][]{{3, 4}}, () -> run(iv(3, 4)));
        T.check("empty input", new int[0][], () -> run());
        T.check("no overlaps stay separate", new int[][]{{1, 2}, {3, 4}, {5, 6}}, () -> run(iv(5, 6), iv(1, 2), iv(3, 4)));
        T.check("identical intervals", new int[][]{{2, 3}}, () -> run(iv(2, 3), iv(2, 3), iv(2, 3)));
        T.check("zero-length intervals", new int[][]{{1, 1}, {2, 2}, {3, 3}}, () -> run(iv(3, 3), iv(1, 1), iv(2, 2)));
        T.check("negative values", new int[][]{{-10, 5}}, () -> run(iv(-10, -3), iv(-4, 5)));
        T.check("extreme ints (comparator overflow trap)", new int[][]{{Integer.MIN_VALUE, -1}, {1, Integer.MAX_VALUE}},
                () -> run(iv(1, Integer.MAX_VALUE), iv(Integer.MIN_VALUE, -1)));
        for (int s = 1; s <= 5; s++) {
            Random r = new Random(s);
            int n = 1 + r.nextInt(9);
            int[][] in = new int[n][];
            for (int i = 0; i < n; i++) { int a = r.nextInt(30); in[i] = iv(a, a + r.nextInt(6)); }
            T.check("random vs brute force #" + s, brute(in), () -> {
                int[][] copy = new int[n][];
                for (int i = 0; i < n; i++) copy[i] = in[i].clone();
                return new MergeIntervals().merge(copy);
            });
        }
        T.checkWithin("perf 100k intervals", 1500, new int[][]{{0, 2 * 100_000}}, () -> {
            int n = 100_000;
            int[][] in = new int[n][];
            for (int i = 0; i < n; i++) in[i] = iv(2 * (n - 1 - i), 2 * (n - 1 - i) + 2); // reversed, each touches the next
            return run(in);
        });
        T.done();
    }
}

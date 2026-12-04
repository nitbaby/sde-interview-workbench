import java.util.*;

public class TopKFrequentTest {
    static int[] run(int k, int... nums) { return T.sorted(new TopKFrequent().topKFrequent(nums, k)); }

    public static void main(String[] args) {
        T.start("TopKFrequent");
        T.check("example 1", new int[]{1, 2}, () -> run(2, 1, 1, 1, 2, 2, 3));
        T.check("single element", new int[]{1}, () -> run(1, 1));
        T.check("k = 1", new int[]{5}, () -> run(1, 5, 3, 5, 3, 5, 9));
        T.check("k = number of distinct", new int[]{1, 2, 3}, () -> run(3, 3, 2, 1, 1, 2, 3));
        T.check("negatives", new int[]{-1, 4}, () -> run(2, -1, -1, 4, 4, 4, 7, -1, 7, -1));
        T.check("returns exactly k items", 2, () -> new TopKFrequent().topKFrequent(new int[]{1, 1, 1, 2, 2, 3}, 2).length);
        T.check("large values", new int[]{Integer.MIN_VALUE, Integer.MAX_VALUE}, () -> run(2, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, 0));
        T.checkWithin("perf 100k, 50k distinct", 1500, new int[]{7, 13}, () -> {
            int[] a = new int[100_000];
            for (int i = 0; i < a.length; i++) a[i] = 100 + i % 50_000;     // each value twice
            for (int i = 0; i < 10; i++) { a[i] = 7; a[10 + i] = 13; }       // 7 and 13 clearly top
            for (int i = 0; i < 5; i++) a[30 + i] = 7;
            return run(2, a);
        });
        T.done();
    }
}

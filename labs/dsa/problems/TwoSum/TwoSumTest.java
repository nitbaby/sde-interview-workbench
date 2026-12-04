import java.util.*;

public class TwoSumTest {
    public static void main(String[] args) {
        T.start("TwoSum");
        T.check("example 1", new int[]{0, 1}, () -> T.sorted(new TwoSum().twoSum(new int[]{2, 7, 11, 15}, 9)));
        T.check("duplicates", new int[]{0, 1}, () -> T.sorted(new TwoSum().twoSum(new int[]{3, 3}, 6)));
        T.check("answer not at start", new int[]{1, 2}, () -> T.sorted(new TwoSum().twoSum(new int[]{3, 2, 4}, 6)));
        T.check("negatives", new int[]{0, 2}, () -> T.sorted(new TwoSum().twoSum(new int[]{-3, 4, 3, 90}, 0)));
        T.check("zeros", new int[]{1, 3}, () -> T.sorted(new TwoSum().twoSum(new int[]{5, 0, 7, 0}, 0)));
        T.check("same element not used twice", new int[]{0, 3}, () -> T.sorted(new TwoSum().twoSum(new int[]{5, 1, 2, 5}, 10)));
        T.check("int overflow in complement", new int[]{2, 3}, () -> T.sorted(new TwoSum().twoSum(new int[]{-2_000_000_000, -294_967_296, 1, 1_999_999_999}, 2_000_000_000)));
        T.checkWithin("perf 100k", 1000, new int[]{99_998, 99_999}, () -> {
            int n = 100_000;
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = i * 2;           // evens: 0..199_998
            a[n - 2] = 1_000_001; a[n - 1] = 1_000_003;          // unique pair at the end
            return T.sorted(new TwoSum().twoSum(a, 2_000_004));
        });
        T.done();
    }
}

import java.util.*;

public class DailyTemperaturesTest {
    static int[] run(int... t) { return new DailyTemperatures().dailyTemperatures(t); }

    static int[] brute(int[] t) {
        int[] r = new int[t.length];
        for (int i = 0; i < t.length; i++)
            for (int j = i + 1; j < t.length; j++)
                if (t[j] > t[i]) { r[i] = j - i; break; }
        return r;
    }

    public static void main(String[] args) {
        T.start("DailyTemperatures");
        T.check("example 1", new int[]{1, 1, 4, 2, 1, 1, 0, 0}, () -> run(73, 74, 75, 71, 69, 72, 76, 73));
        T.check("increasing", new int[]{1, 1, 1, 0}, () -> run(30, 40, 50, 60));
        T.check("decreasing", new int[]{0, 0, 0}, () -> run(90, 80, 70));
        T.check("single", new int[]{0}, () -> run(50));
        T.check("equal temps are not warmer", new int[]{0, 0, 0}, () -> run(60, 60, 60));
        T.check("equal then warmer", new int[]{3, 2, 1, 0}, () -> run(60, 60, 60, 61));
        int[] r = new Random(3).ints(30, 30, 40).toArray();
        T.check("random vs brute force", brute(r), () -> run(r));
        T.checkWithin("perf 100k: slow decline then one hot day", 1000, expectedSpike(100_000), () -> {
            int n = 100_000;
            int[] t = new int[n];
            for (int i = 0; i < n - 1; i++) t[i] = 99 - (int) ((long) i * 69 / n); // non-increasing 99..30
            t[n - 1] = 100;
            return run(t);
        });
        T.done();
    }

    static int[] expectedSpike(int n) {
        int[] e = new int[n];
        for (int i = 0; i < n - 1; i++) e[i] = n - 1 - i;
        return e;
    }
}

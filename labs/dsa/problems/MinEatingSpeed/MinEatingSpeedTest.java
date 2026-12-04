import java.util.*;

public class MinEatingSpeedTest {
    static int run(int h, int... piles) { return new MinEatingSpeed().minEatingSpeed(piles, h); }

    static int brute(int[] piles, int h) {
        for (int k = 1; ; k++) {
            long t = 0;
            for (int p : piles) t += (p + k - 1) / k;
            if (t <= h) return k;
        }
    }

    public static void main(String[] args) {
        T.start("MinEatingSpeed");
        T.check("example 1", 4, () -> run(8, 3, 6, 7, 11));
        T.check("example 2", 30, () -> run(5, 30, 11, 23, 4, 20));
        T.check("example 3", 23, () -> run(6, 30, 11, 23, 4, 20));
        T.check("single pile, plenty of time", 1, () -> run(10, 10));
        T.check("single pile, tight", 10, () -> run(1, 10));
        T.check("h equals pile count -> max pile", 7, () -> run(3, 7, 7, 1));
        T.check("all ones", 1, () -> run(3, 1, 1, 1));
        for (int s = 1; s <= 4; s++) {
            Random r = new Random(s);
            int[] piles = new int[1 + r.nextInt(8)];
            for (int i = 0; i < piles.length; i++) piles[i] = 1 + r.nextInt(60);
            int h = piles.length + r.nextInt(40);
            T.check("random vs brute force #" + s, brute(piles, h), () -> run(h, piles));
        }
        T.checkWithin("huge values (needs long for hours)", 1000, 1_000_000_000, () -> {
            int[] p = new int[10_000];
            Arrays.fill(p, 1_000_000_000);
            return run(10_000, p);
        });
        T.checkWithin("huge values loose h", 1000, 10_000, () -> {
            int[] p = new int[10_000];
            Arrays.fill(p, 1_000_000_000);
            return run(1_000_000_000, p); // 10_000 * ceil(1e9/k) <= 1e9  <=>  k >= 10_000
        });
        T.checkWithin("hours total overflows int on the way (use long)", 1000, 5000, () -> {
            int[] p = new int[10_000];
            Arrays.fill(p, 1_000_000_000);
            return run(2_000_000_000, p); // k=5000 -> exactly 2e9 hours; k=3815 -> 2.6e9 hours (overflows int)
        });
        T.done();
    }
}

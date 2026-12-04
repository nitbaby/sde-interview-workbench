import java.util.*;

public class CoinChangeTest {
    static int run(int amount, int... coins) { return new CoinChange().coinChange(coins, amount); }

    /** Independent reference: plain exponential recursion (small inputs only). */
    static int brute(int[] coins, int amount) {
        if (amount == 0) return 0;
        int best = -1;
        for (int c : coins) {
            if (c > amount) continue;
            int sub = brute(coins, amount - c);
            if (sub >= 0 && (best < 0 || sub + 1 < best)) best = sub + 1;
        }
        return best;
    }

    public static void main(String[] args) {
        T.start("CoinChange");
        T.check("example 1", 3, () -> run(11, 1, 2, 5));
        T.check("impossible", -1, () -> run(3, 2));
        T.check("amount zero", 0, () -> run(0, 1));
        T.check("amount zero, big coin", 0, () -> run(0, 5));
        T.check("single coin exact", 1, () -> run(7, 7));
        T.check("greedy fails: 6 = 3+3 not 4+1+1", 2, () -> run(6, 1, 3, 4));
        T.check("greedy fails: 11 = 5+6 not 9+1+1", 2, () -> run(11, 1, 5, 6, 9));
        T.check("coin bigger than amount ignored", 2, () -> run(4, 100, 2, 3_000_000));
        T.check("huge coin values (int overflow trap)", 1, () -> run(5, Integer.MAX_VALUE, 5));
        T.check("unreachable with only large coins", -1, () -> run(7, 5, 10));
        T.check("duplicate coins", 3, () -> run(9, 3, 3, 3));
        T.check("classic hard case", 20, () -> run(6249, 186, 419, 83, 408));
        for (int s = 1; s <= 5; s++) {
            Random r = new Random(s);
            int k = 1 + r.nextInt(4);
            int[] coins = new int[k];
            for (int i = 0; i < k; i++) coins[i] = 1 + r.nextInt(9);
            int amount = r.nextInt(25);
            T.check("random vs brute force #" + s, brute(coins, amount), () -> new CoinChange().coinChange(coins, amount));
        }
        T.checkWithin("perf amount=10000 coins {1,2,5}", 1000, 2000, () -> run(10_000, 1, 2, 5));
        T.done();
    }
}

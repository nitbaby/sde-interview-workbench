import java.util.*;

/*
 * COIN CHANGE  (pattern: 1-D dynamic programming, unbounded knapsack)
 * LeetCode: "Coin Change"  https://leetcode.com/problems/coin-change/
 *
 * Given coin denominations and a target amount, return the FEWEST coins that sum to
 * exactly amount (unlimited supply of each coin). Return -1 if it is impossible.
 *
 * Constraints: 1 <= coins.length <= 12, 1 <= coins[i] <= 2^31-1, 0 <= amount <= 10_000.
 * Note: greedy (largest coin first) is WRONG for general coin sets.
 *
 * Examples:
 *   coins=[1,2,5], amount=11 -> 3   (5+5+1)
 *   coins=[2],     amount=3  -> -1
 *   coins=[1],     amount=0  -> 0
 *
 * Hints:
 *   1. Let dp[a] = fewest coins to make amount a. dp[0] = 0.
 *   2. dp[a] = 1 + min(dp[a - c]) over coins c <= a with dp[a - c] reachable.
 *   3. Initialize dp with a sentinel larger than any answer (amount + 1); if dp[amount] stays there return -1.
 *      Careful: a coin value can exceed amount (and int overflow if you add to MAX_VALUE).
 *
 * Expected: O(amount * coins) time, O(amount) space.
 */
public class CoinChange {
    public int coinChange(int[] coins, int amount) {
        throw new UnsupportedOperationException("TODO");
    }
}

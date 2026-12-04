import java.util.*;

/*
 * DAILY TEMPERATURES  (pattern: monotonic stack)
 * LeetCode: "Daily Temperatures"  https://leetcode.com/problems/daily-temperatures/
 *
 * For each day i, return how many days you must wait until a warmer temperature.
 * If there is no future warmer day, the answer for that day is 0.
 *
 * Constraints: 1 <= temperatures.length <= 100_000, 30 <= temperatures[i] <= 100.
 *
 * Examples:
 *   [73,74,75,71,69,72,76,73] -> [1,1,4,2,1,1,0,0]
 *   [30,40,50,60]             -> [1,1,1,0]
 *
 * Hints:
 *   1. Brute force scans forward from each day: O(n^2). What work repeats?
 *   2. Keep a stack of indices of days still waiting for a warmer day.
 *   3. For today's temp, pop every index with a colder temp; answer[idx] = today - idx. Then push today.
 *
 * Expected: O(n) time (each index pushed/popped once), O(n) space.
 */
public class DailyTemperatures {
    public int[] dailyTemperatures(int[] temperatures) {
        throw new UnsupportedOperationException("TODO");
    }
}

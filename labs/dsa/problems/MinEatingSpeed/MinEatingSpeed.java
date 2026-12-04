import java.util.*;

/*
 * KOKO EATING BANANAS  (pattern: binary search on the answer)
 * LeetCode: "Koko Eating Bananas"  https://leetcode.com/problems/koko-eating-bananas/
 *
 * piles[i] bananas in pile i. Koko eats k bananas/hour from ONE pile per hour (if the
 * pile has fewer than k she finishes it and waits out the hour). She has h hours.
 * Return the minimum integer k so she finishes all piles within h hours.
 *
 * Constraints: 1 <= piles.length <= 10_000, piles.length <= h <= 1_000_000_000,
 *              1 <= piles[i] <= 1_000_000_000 (hours needed can exceed int: use long).
 *
 * Examples:
 *   piles=[3,6,7,11], h=8      -> 4
 *   piles=[30,11,23,4,20], h=5 -> 30
 *   piles=[30,11,23,4,20], h=6 -> 23
 *
 * Hints:
 *   1. If you know k, the hours needed is sum(ceil(pile / k)). Computable in O(n).
 *   2. Hours needed only decreases as k grows: feasibility is monotonic.
 *   3. Binary search k in [1, max(piles)] for the smallest feasible k.
 *
 * Expected: O(n log(max pile)) time, O(1) space.
 */
public class MinEatingSpeed {
    public int minEatingSpeed(int[] piles, int h) {
        throw new UnsupportedOperationException("TODO");
    }
}

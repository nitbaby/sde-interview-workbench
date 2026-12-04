import java.util.*;

/*
 * TOP K FREQUENT ELEMENTS  (pattern: heap / bucket sort)
 * LeetCode: "Top K Frequent Elements"  https://leetcode.com/problems/top-k-frequent-elements/
 *
 * Return the k most frequent values of nums, in any order. The answer is guaranteed
 * to be unique (no ties across the cut-off).
 *
 * Constraints: 1 <= nums.length <= 100_000, 1 <= k <= number of distinct values.
 * Follow-up: do better than O(n log n).
 *
 * Examples:
 *   nums=[1,1,1,2,2,3], k=2 -> [1,2]
 *   nums=[1], k=1           -> [1]
 *
 * Hints:
 *   1. First count frequencies with a HashMap.
 *   2. Keep a MIN-heap of size k ordered by frequency; pop when it grows beyond k.
 *   3. Alternative in O(n): bucket[f] holds values with frequency f; scan buckets from high to low.
 *
 * Expected: O(n log k) with a heap (O(n) with buckets), O(n) space.
 */
public class TopKFrequent {
    public int[] topKFrequent(int[] nums, int k) {
        throw new UnsupportedOperationException("TODO");
    }
}

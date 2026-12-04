import java.util.*;

/*
 * 3SUM  (pattern: sort + two pointers)   LeetCode: "3Sum"  https://leetcode.com/problems/3sum/
 *
 * Return all unique triplets [a,b,c] from nums with a+b+c == 0. The result must not
 * contain duplicate triplets. Order of triplets / order inside a triplet does not matter.
 *
 * Constraints: 0 <= nums.length <= 3000, -100_000 <= nums[i] <= 100_000.
 *
 * Examples:
 *   [-1,0,1,2,-1,-4] -> [[-1,-1,2],[-1,0,1]]
 *   [0,0,0,0]        -> [[0,0,0]]
 *   [1,2]            -> []
 *
 * Hints:
 *   1. Fix one number; the rest is "Two Sum II" (sorted array, two pointers).
 *   2. Sort first. Duplicates become adjacent, so you can skip equal values.
 *   3. Skip duplicate values for i, and after finding a triplet advance lo/hi past duplicates.
 *
 * Expected: O(n^2) time, O(1) extra space (besides output and sort).
 */
public class ThreeSum {
    public List<List<Integer>> threeSum(int[] nums) {
        throw new UnsupportedOperationException("TODO");
    }
}

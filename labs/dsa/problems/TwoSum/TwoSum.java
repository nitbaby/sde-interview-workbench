import java.util.*;

/*
 * TWO SUM  (pattern: hash map)   LeetCode: "Two Sum"  https://leetcode.com/problems/two-sum/
 *
 * Given an int array nums and an int target, return the indices of the two numbers
 * that add up to target. Exactly one valid answer exists; you may not use the same
 * element twice. Return the two indices in any order.
 *
 * Constraints: 2 <= nums.length <= 100_000, values fit in int (watch overflow of sums!).
 *
 * Examples:
 *   twoSum([2,7,11,15], 9) -> [0,1]
 *   twoSum([3,3], 6)       -> [0,1]
 *
 * Hints (open one at a time):
 *   1. Brute force is O(n^2). For each x, what exactly are you searching for?
 *   2. You are looking for target - x. How can you answer "have I seen this value?" in O(1)?
 *   3. One pass: before inserting nums[i] into a value->index map, check if target - nums[i] is already there.
 *
 * Expected: O(n) time, O(n) space.
 */
public class TwoSum {
    public int[] twoSum(int[] nums, int target) {
        throw new UnsupportedOperationException("TODO");
    }
}

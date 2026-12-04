import java.util.*;

/*
 * SUBSETS  (pattern: backtracking, include/exclude)
 * LeetCode: "Subsets"  https://leetcode.com/problems/subsets/
 *
 * Given an int array of UNIQUE elements, return all possible subsets (the power set),
 * including the empty set. The solution set must not contain duplicates. Order of
 * subsets and order inside a subset do not matter (the tests ignore both).
 *
 * Constraints: 0 <= nums.length <= 16 in tests (2^n subsets).
 *
 * Examples:
 *   [1,2,3] -> [[],[1],[2],[1,2],[3],[1,3],[2,3],[1,2,3]]
 *   [0]     -> [[],[0]]
 *
 * Hints:
 *   1. For each element you make a binary choice: in the subset or not.
 *   2. Recursive helper(start, current): add a COPY of current to the result at every call.
 *   3. For i from start: current.add(nums[i]); helper(i+1); current.remove(last)  (choose, explore, un-choose).
 *
 * Expected: O(n * 2^n) time (copying each subset), O(n) recursion depth besides output.
 */
public class Subsets {
    public List<List<Integer>> subsets(int[] nums) {
        throw new UnsupportedOperationException("TODO");
    }
}

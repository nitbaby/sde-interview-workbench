import java.util.*;

/** Reference solution. Time O(n * 2^n), space O(n) recursion plus output: backtracking. */
public class Subsets {
    public List<List<Integer>> subsets(int[] nums) {
        List<List<Integer>> out = new ArrayList<>();
        backtrack(nums, 0, new ArrayList<>(), out);
        return out;
    }

    private void backtrack(int[] nums, int start, List<Integer> cur, List<List<Integer>> out) {
        out.add(new ArrayList<>(cur)); // every node of the recursion tree is a subset
        for (int i = start; i < nums.length; i++) {
            cur.add(nums[i]);
            backtrack(nums, i + 1, cur, out);
            cur.remove(cur.size() - 1);
        }
    }
}

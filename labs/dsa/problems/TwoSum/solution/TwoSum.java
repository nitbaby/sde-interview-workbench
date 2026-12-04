import java.util.*;

/** Reference solution. Time O(n), space O(n): one pass with a value -> index map. */
public class TwoSum {
    public int[] twoSum(int[] nums, int target) {
        Map<Long, Integer> seen = new HashMap<>();
        for (int i = 0; i < nums.length; i++) {
            Integer j = seen.get((long) target - nums[i]); // long avoids int overflow
            if (j != null) return new int[] {j, i};
            seen.put((long) nums[i], i);
        }
        throw new IllegalArgumentException("no solution");
    }
}

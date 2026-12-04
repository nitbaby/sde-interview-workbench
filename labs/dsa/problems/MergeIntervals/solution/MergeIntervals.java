import java.util.*;

/** Reference solution. Time O(n log n), space O(n): sort by start then sweep. */
public class MergeIntervals {
    public int[][] merge(int[][] intervals) {
        if (intervals.length == 0) return new int[0][];
        Arrays.sort(intervals, (a, b) -> Integer.compare(a[0], b[0]));
        List<int[]> out = new ArrayList<>();
        int[] cur = intervals[0].clone();
        for (int i = 1; i < intervals.length; i++) {
            int[] next = intervals[i];
            if (next[0] <= cur[1]) cur[1] = Math.max(cur[1], next[1]);
            else { out.add(cur); cur = next.clone(); }
        }
        out.add(cur);
        return out.toArray(new int[0][]);
    }
}

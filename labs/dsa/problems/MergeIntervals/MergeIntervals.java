import java.util.*;

/*
 * MERGE INTERVALS  (pattern: sort + sweep)
 * LeetCode: "Merge Intervals"  https://leetcode.com/problems/merge-intervals/
 *
 * Merge all overlapping intervals and return the non-overlapping result sorted by
 * start. Intervals that merely touch ([1,4] and [4,5]) DO merge.
 * The input is NOT sorted. You may modify the input array.
 *
 * Constraints: 0 <= intervals.length <= 100_000, start <= end, values fit in int.
 *
 * Examples:
 *   [[1,3],[2,6],[8,10],[15,18]] -> [[1,6],[8,10],[15,18]]
 *   [[1,4],[4,5]]                -> [[1,5]]
 *
 * Hints:
 *   1. Which order makes overlapping intervals adjacent? Sort by start.
 *   2. Keep the last interval of the result; if next.start <= last.end they overlap.
 *   3. When merging, last.end = max(last.end, next.end) (the next one may be fully inside!). Else append it.
 *      Compare with Integer.compare, not subtraction (overflow).
 *
 * Expected: O(n log n) time, O(n) output space.
 */
public class MergeIntervals {
    public int[][] merge(int[][] intervals) {
        throw new UnsupportedOperationException("TODO");
    }
}

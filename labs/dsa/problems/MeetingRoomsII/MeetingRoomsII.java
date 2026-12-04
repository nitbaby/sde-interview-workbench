import java.util.*;

/*
 * MEETING ROOMS II  (pattern: intervals + min-heap of end times / sweep line)
 * LeetCode: "Meeting Rooms II"  https://leetcode.com/problems/meeting-rooms-ii/
 *
 * intervals[i] = {start, end} is a meeting on [start, end). Return the minimum number
 * of rooms needed so no two meetings in the same room overlap. A meeting may start
 * exactly when another ends (end == start does NOT conflict).
 *
 * Constraints: 0 <= intervals.length <= 100_000, start < end.
 *
 * Examples:
 *   [[0,30],[5,10],[15,20]] -> 2
 *   [[7,10],[2,4]]          -> 1
 *   [[1,5],[5,9]]           -> 1
 *
 * Hints:
 *   1. At any moment you need as many rooms as there are meetings in progress. Find the maximum.
 *   2. Sort by start. Keep a min-heap of end times of meetings currently using a room.
 *   3. For each meeting: if heap.peek() <= start, that room is free, so poll it. Push this end. Answer = max heap size
 *      (or the final size). Alternative: sort starts and ends separately and sweep two pointers.
 *
 * Expected: O(n log n) time, O(n) space.
 */
public class MeetingRoomsII {
    public int minMeetingRooms(int[][] intervals) {
        throw new UnsupportedOperationException("TODO");
    }
}

import java.util.*;

/** Reference solution. Time O(n log n), space O(n): sort by start, min-heap of end times. */
public class MeetingRoomsII {
    public int minMeetingRooms(int[][] intervals) {
        int[][] sorted = intervals.clone();
        Arrays.sort(sorted, (a, b) -> Integer.compare(a[0], b[0]));
        PriorityQueue<Integer> ends = new PriorityQueue<>();
        for (int[] m : sorted) {
            if (!ends.isEmpty() && ends.peek() <= m[0]) ends.poll(); // reuse the room that frees up first
            ends.add(m[1]);
        }
        return ends.size();
    }
}

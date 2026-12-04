import java.util.*;

public class MeetingRoomsIITest {
    static int run(int[]... in) { return new MeetingRoomsII().minMeetingRooms(in); }
    static int[] iv(int a, int b) { return new int[]{a, b}; }

    /** Independent reference: max number of meetings active at any integer time. */
    static int brute(int[][] in) {
        int best = 0;
        for (int t = 0; t <= 60; t++) {
            int c = 0;
            for (int[] m : in) if (m[0] <= t && t < m[1]) c++;
            best = Math.max(best, c);
        }
        return best;
    }

    public static void main(String[] args) {
        T.start("MeetingRoomsII");
        T.check("example 1", 2, () -> run(iv(0, 30), iv(5, 10), iv(15, 20)));
        T.check("example 2", 1, () -> run(iv(7, 10), iv(2, 4)));
        T.check("back-to-back needs one room", 1, () -> run(iv(1, 5), iv(5, 9)));
        T.check("empty", 0, () -> run());
        T.check("single meeting", 1, () -> run(iv(3, 8)));
        T.check("all identical", 4, () -> run(iv(1, 2), iv(1, 2), iv(1, 2), iv(1, 2)));
        T.check("nested meetings", 3, () -> run(iv(1, 10), iv(2, 9), iv(3, 8)));
        T.check("unsorted input", 3, () -> run(iv(10, 20), iv(1, 11), iv(5, 15), iv(30, 40)));
        T.check("room reused many times", 2, () -> run(iv(0, 5), iv(1, 6), iv(5, 10), iv(6, 11), iv(10, 15), iv(11, 16)));
        T.check("chained meetings touching at boundaries", 2, () -> run(iv(1, 3), iv(3, 6), iv(2, 4), iv(4, 7)));
        for (int s = 1; s <= 5; s++) {
            Random r = new Random(s);
            int n = 1 + r.nextInt(12);
            int[][] in = new int[n][];
            for (int i = 0; i < n; i++) { int a = r.nextInt(50); in[i] = iv(a, a + 1 + r.nextInt(10)); }
            T.check("random vs brute force #" + s, brute(in), () -> new MeetingRoomsII().minMeetingRooms(in));
        }
        T.checkWithin("perf 100k meetings", 1500, 1000, () -> {
            int n = 100_000;
            int[][] in = new int[n][];
            for (int i = 0; i < n; i++) in[i] = iv(i, i + 1000); // sliding window of 1000 overlapping meetings
            return run(in);
        });
        T.done();
    }
}

import java.util.*;

public class CourseScheduleTest {
    static boolean run(int n, int[]... pre) { return new CourseSchedule().canFinish(n, pre); }

    /** Independent reference: transitive closure (Floyd-Warshall); cycle iff some node reaches itself. */
    static boolean brute(int n, int[][] pre) {
        boolean[][] r = new boolean[n][n];
        for (int[] p : pre) r[p[1]][p[0]] = true;
        for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) if (r[i][k] && r[k][j]) r[i][j] = true;
        for (int i = 0; i < n; i++) if (r[i][i]) return false;
        return true;
    }

    public static void main(String[] args) {
        T.start("CourseSchedule");
        T.check("simple chain", true, () -> run(2, new int[]{1, 0}));
        T.check("two-node cycle", false, () -> run(2, new int[]{1, 0}, new int[]{0, 1}));
        T.check("no prerequisites", true, () -> run(5));
        T.check("single course", true, () -> run(1));
        T.check("self loop", false, () -> run(1, new int[]{0, 0}));
        T.check("diamond (no cycle)", true, () -> run(4, new int[]{1, 0}, new int[]{2, 0}, new int[]{3, 1}, new int[]{3, 2}));
        T.check("long cycle", false, () -> run(4, new int[]{1, 0}, new int[]{2, 1}, new int[]{3, 2}, new int[]{0, 3}));
        T.check("cycle not touching node 0", false, () -> run(5, new int[]{1, 0}, new int[]{3, 2}, new int[]{4, 3}, new int[]{2, 4}));
        T.check("duplicate edges, no cycle", true, () -> run(3, new int[]{1, 0}, new int[]{1, 0}, new int[]{2, 1}));
        T.check("disconnected components, one cyclic", false, () -> run(6, new int[]{1, 0}, new int[]{2, 1}, new int[]{4, 3}, new int[]{3, 4}));
        for (int s = 1; s <= 6; s++) {
            Random r = new Random(s);
            int n = 3 + r.nextInt(6), m = r.nextInt(n + 2);
            int[][] pre = new int[m][2];
            for (int[] p : pre) { p[0] = r.nextInt(n); p[1] = r.nextInt(n); }
            T.check("random vs closure #" + s + " (n=" + n + ", m=" + m + ")", brute(n, pre), () -> new CourseSchedule().canFinish(n, pre));
        }
        T.checkWithin("perf: chain of 100k (deep, acyclic)", 1500, true, () -> {
            int n = 100_000;
            int[][] pre = new int[n - 1][];
            for (int i = 1; i < n; i++) pre[i - 1] = new int[]{i, i - 1};
            return new CourseSchedule().canFinish(n, pre);
        });
        T.checkWithin("perf: chain of 100k closed into a cycle", 1500, false, () -> {
            int n = 100_000;
            int[][] pre = new int[n][];
            for (int i = 1; i < n; i++) pre[i - 1] = new int[]{i, i - 1};
            pre[n - 1] = new int[]{0, n - 1};
            return new CourseSchedule().canFinish(n, pre);
        });
        T.done();
    }
}

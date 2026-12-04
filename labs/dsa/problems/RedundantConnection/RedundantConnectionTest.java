import java.util.*;

public class RedundantConnectionTest {
    static int[] run(int[]... e) { return new RedundantConnection().findRedundantConnection(e); }

    /** Independent reference: last edge whose removal leaves a connected graph. */
    static int[] brute(int[][] e) {
        int n = e.length;
        for (int skip = n - 1; skip >= 0; skip--) {
            List<List<Integer>> adj = new ArrayList<>();
            for (int i = 0; i <= n; i++) adj.add(new ArrayList<>());
            for (int i = 0; i < n; i++) if (i != skip) { adj.get(e[i][0]).add(e[i][1]); adj.get(e[i][1]).add(e[i][0]); }
            boolean[] seen = new boolean[n + 1];
            Deque<Integer> st = new ArrayDeque<>();
            st.push(1); seen[1] = true; int cnt = 1;
            while (!st.isEmpty()) for (int v : adj.get(st.pop())) if (!seen[v]) { seen[v] = true; cnt++; st.push(v); }
            if (cnt == n) return e[skip];
        }
        return null;
    }

    public static void main(String[] args) {
        T.start("RedundantConnection");
        T.check("triangle", new int[]{2, 3}, () -> run(new int[]{1, 2}, new int[]{1, 3}, new int[]{2, 3}));
        T.check("cycle plus tail", new int[]{1, 4}, () -> run(new int[]{1, 2}, new int[]{2, 3}, new int[]{3, 4}, new int[]{1, 4}, new int[]{1, 5}));
        T.check("returns last cycle edge in input order", new int[]{1, 4}, () -> run(new int[]{2, 3}, new int[]{3, 4}, new int[]{1, 2}, new int[]{1, 4}, new int[]{4, 5}));
        T.check("redundant edge appears early, tree grows after", new int[]{2, 3}, () -> run(new int[]{1, 2}, new int[]{1, 3}, new int[]{2, 3}, new int[]{3, 4}, new int[]{4, 5}));
        T.check("reversed endpoints", new int[]{3, 1}, () -> run(new int[]{1, 2}, new int[]{2, 3}, new int[]{3, 1}));
        T.check("long cycle", new int[]{5, 1}, () -> run(new int[]{1, 2}, new int[]{2, 3}, new int[]{3, 4}, new int[]{4, 5}, new int[]{5, 1}));
        for (int s = 1; s <= 5; s++) {
            Random r = new Random(s);
            int n = 4 + r.nextInt(9);
            List<int[]> es = new ArrayList<>();
            for (int v = 2; v <= n; v++) es.add(new int[]{1 + r.nextInt(v - 1), v});   // random tree
            int a, b;
            do { a = 1 + r.nextInt(n); b = 1 + r.nextInt(n); } while (a == b || hasEdge(es, a, b));
            es.add(new int[]{a, b});
            Collections.shuffle(es, r);
            int[][] e = es.toArray(new int[0][]);
            T.check("random vs brute force #" + s + " (n=" + n + ")", brute(e), () -> new RedundantConnection().findRedundantConnection(e));
        }
        T.checkWithin("perf: path of 100k + closing edge", 1500, new int[]{1, 100_000}, () -> {
            int n = 100_000;
            int[][] e = new int[n][];
            for (int i = 1; i < n; i++) e[i - 1] = new int[]{i, i + 1};
            e[n - 1] = new int[]{1, n};
            return new RedundantConnection().findRedundantConnection(e);
        });
        T.done();
    }

    static boolean hasEdge(List<int[]> es, int a, int b) {
        for (int[] e : es) if ((e[0] == a && e[1] == b) || (e[0] == b && e[1] == a)) return true;
        return false;
    }
}

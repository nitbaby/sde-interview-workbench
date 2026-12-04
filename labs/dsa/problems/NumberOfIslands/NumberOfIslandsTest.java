import java.util.*;

public class NumberOfIslandsTest {
    static char[][] g(String... rows) {
        char[][] g = new char[rows.length][];
        for (int i = 0; i < rows.length; i++) g[i] = rows[i].toCharArray();
        return g;
    }

    static int run(String... rows) { return new NumberOfIslands().numIslands(g(rows)); }

    /** Independent reference: union-find over land cells. */
    static int brute(char[][] g) {
        int R = g.length, C = R == 0 ? 0 : g[0].length;
        int[] p = new int[R * C];
        for (int i = 0; i < p.length; i++) p[i] = i;
        int comps = 0;
        for (int r = 0; r < R; r++) for (int c = 0; c < C; c++) if (g[r][c] == '1') comps++;
        for (int r = 0; r < R; r++)
            for (int c = 0; c < C; c++) {
                if (g[r][c] != '1') continue;
                if (r + 1 < R && g[r + 1][c] == '1' && uni(p, r * C + c, (r + 1) * C + c)) comps--;
                if (c + 1 < C && g[r][c + 1] == '1' && uni(p, r * C + c, r * C + c + 1)) comps--;
            }
        return comps;
    }
    static int find(int[] p, int x) { while (p[x] != x) { p[x] = p[p[x]]; x = p[x]; } return x; }
    static boolean uni(int[] p, int a, int b) { a = find(p, a); b = find(p, b); if (a == b) return false; p[a] = b; return true; }

    public static void main(String[] args) {
        T.start("NumberOfIslands");
        T.check("example 1 (one island)", 1, () -> run("11110", "11010", "11000", "00000"));
        T.check("example 2 (three islands)", 3, () -> run("11000", "11000", "00100", "00011"));
        T.check("empty grid", 0, () -> new NumberOfIslands().numIslands(new char[0][0]));
        T.check("single land", 1, () -> run("1"));
        T.check("single water", 0, () -> run("0"));
        T.check("all water", 0, () -> run("000", "000"));
        T.check("diagonal pair = 2 islands", 2, () -> run("10", "01"));
        T.check("checkerboard 3x3", 5, () -> run("101", "010", "101"));
        T.check("snake shape is one island", 1, () -> run("11111", "00001", "11111", "10000", "11111"));
        T.check("single column", 2, () -> run("1", "0", "1", "1"));
        T.check("single row", 3, () -> run("10101"));
        for (int s = 1; s <= 4; s++) {
            char[][] base = rand(s, 12, 15);
            T.check("random vs union-find #" + s, brute(base), () -> new NumberOfIslands().numIslands(copy(base)));
        }
        T.checkWithin("perf 300x300 all land (deep DFS)", 2000, 1, () -> {
            char[][] big = new char[300][300];
            for (char[] row : big) Arrays.fill(row, '1');
            return new NumberOfIslands().numIslands(big);
        });
        T.checkWithin("perf 300x300 checkerboard", 2000, 45_000, () -> {
            char[][] big = new char[300][300];
            for (int r = 0; r < 300; r++) for (int c = 0; c < 300; c++) big[r][c] = (r + c) % 2 == 0 ? '1' : '0';
            return new NumberOfIslands().numIslands(big);
        });
        T.done();
    }

    static char[][] copy(char[][] g) { char[][] c = new char[g.length][]; for (int i = 0; i < g.length; i++) c[i] = g[i].clone(); return c; }

    static char[][] rand(long seed, int R, int C) {
        Random r = new Random(seed);
        char[][] g = new char[R][C];
        for (char[] row : g) for (int j = 0; j < C; j++) row[j] = r.nextInt(100) < 45 ? '1' : '0';
        return g;
    }
}

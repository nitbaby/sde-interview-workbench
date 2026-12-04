import java.util.*;

/*
 * NUMBER OF ISLANDS  (pattern: grid DFS/BFS flood fill)
 * LeetCode: "Number of Islands"  https://leetcode.com/problems/number-of-islands/
 *
 * grid[r][c] is '1' (land) or '0' (water). An island is a maximal group of land cells
 * connected 4-directionally (up/down/left/right). Return the number of islands.
 * You may modify the grid (tests give you a fresh copy each time).
 *
 * Constraints: 0 <= rows, cols <= 300 in tests. Beware: recursive DFS on a 300x300
 * all-land grid goes ~90k frames deep; run.sh gives the JVM a large stack, but an
 * iterative BFS/stack is the safer habit.
 *
 * Examples:
 *   11000        -> 3 islands
 *   11000
 *   00100
 *   00011
 *
 * Hints:
 *   1. Scan every cell. When you find an unvisited '1', you found a new island: count++.
 *   2. Then "sink" the whole island (mark visited) so you never count it again.
 *   3. Flood fill with DFS or a queue over the 4 neighbours; check bounds before reading grid.
 *
 * Expected: O(rows * cols) time and space (queue/stack worst case).
 */
public class NumberOfIslands {
    public int numIslands(char[][] grid) {
        throw new UnsupportedOperationException("TODO");
    }
}

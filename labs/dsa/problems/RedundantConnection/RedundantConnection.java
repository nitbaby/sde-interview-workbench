import java.util.*;

/*
 * REDUNDANT CONNECTION  (pattern: union-find / disjoint set union)
 * LeetCode: "Redundant Connection"  https://leetcode.com/problems/redundant-connection/
 *
 * A tree with n nodes (labelled 1..n) had ONE extra edge added. edges[i] = {a, b} is
 * an undirected edge. Return an edge that can be removed so the graph is a tree again.
 * If several answers exist, return the one that occurs LAST in the input.
 *
 * Constraints: 3 <= n <= 100_000, edges.length == n, no repeated edges.
 *
 * Examples:
 *   [[1,2],[1,3],[2,3]]               -> [2,3]
 *   [[1,2],[2,3],[3,4],[1,4],[1,5]]   -> [1,4]
 *
 * Hints:
 *   1. Process edges in order, keeping track of which nodes are already connected.
 *   2. An edge whose endpoints are ALREADY connected closes a cycle.
 *   3. Union-find with path compression (+ union by size). union() returning false = redundant edge.
 *
 * Expected: O(n * alpha(n)) time, O(n) space.
 */
public class RedundantConnection {
    public int[] findRedundantConnection(int[][] edges) {
        throw new UnsupportedOperationException("TODO");
    }
}

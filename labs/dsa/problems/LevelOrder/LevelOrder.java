import java.util.*;

/*
 * BINARY TREE LEVEL ORDER TRAVERSAL  (pattern: BFS with level size)
 * LeetCode: "Binary Tree Level Order Traversal"
 *           https://leetcode.com/problems/binary-tree-level-order-traversal/
 *
 * Return the node values level by level, left to right, as a list of lists.
 * TreeNode is provided in harness/TreeNode.java (val, left, right; TreeNode.of(...) builds trees).
 *
 * Constraints: 0 <= nodes <= 100_000 (an empty tree returns an empty list, not [[]]).
 *
 * Examples:
 *   [3,9,20,null,null,15,7] -> [[3],[9,20],[15,7]]
 *   []                      -> []
 *
 * Hints:
 *   1. BFS uses a queue. How do you know where one level ends and the next begins?
 *   2. At the start of each round, freeze size = queue.size(); that many nodes belong to this level.
 *   3. Poll `size` nodes, record values, enqueue non-null children.
 *
 * Expected: O(n) time, O(w) space where w is the max tree width.
 */
public class LevelOrder {
    public List<List<Integer>> levelOrder(TreeNode root) {
        throw new UnsupportedOperationException("TODO");
    }
}

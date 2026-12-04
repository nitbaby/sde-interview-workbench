import java.util.*;

/*
 * LOWEST COMMON ANCESTOR OF A BINARY TREE  (pattern: tree DFS, post-order)
 * LeetCode: "Lowest Common Ancestor of a Binary Tree"
 *           https://leetcode.com/problems/lowest-common-ancestor-of-a-binary-tree/
 *
 * Given a binary tree (NOT necessarily a BST) and two nodes p and q that exist in it,
 * return their lowest common ancestor: the deepest node that has both p and q in its
 * subtree (a node counts as a descendant of itself). Compare nodes by reference.
 *
 * Constraints: 2 <= nodes <= 100_000 (unique values); p and q are distinct nodes of the tree.
 *
 * Examples (tree [3,5,1,6,2,0,8,null,null,7,4]):
 *   p=5, q=1 -> 3        p=5, q=4 -> 5 (a node can be its own ancestor)
 *
 * Hints:
 *   1. If you are at p or q, there is nothing deeper to look for in this branch; return yourself.
 *   2. Recurse into left and right. What does it mean if BOTH sides return non-null?
 *   3. Both non-null -> current node is the LCA. Otherwise return whichever side is non-null (or null).
 *
 * Expected: O(n) time, O(h) space (recursion depth h).
 */
public class LowestCommonAncestor {
    public TreeNode lowestCommonAncestor(TreeNode root, TreeNode p, TreeNode q) {
        throw new UnsupportedOperationException("TODO");
    }
}

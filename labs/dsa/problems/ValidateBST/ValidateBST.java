import java.util.*;

/*
 * VALIDATE BINARY SEARCH TREE  (pattern: tree DFS with bounds / in-order)
 * LeetCode: "Validate Binary Search Tree"
 *           https://leetcode.com/problems/validate-binary-search-tree/
 *
 * Return true if the tree is a valid BST: for every node, ALL values in its left
 * subtree are strictly less and ALL values in its right subtree are strictly greater.
 *
 * Constraints: 0 <= nodes <= 100_000; values are any int (including Integer.MIN_VALUE / MAX_VALUE).
 *
 * Examples:
 *   [2,1,3]        -> true
 *   [5,1,4,null,null,3,6] -> false (4 is in the right subtree of 5 but 4 < 5)
 *
 * Hints:
 *   1. Checking only node vs its direct children is not enough. Why? ([5,1,4,null,null,3,6])
 *   2. Pass an allowed open interval (lo, hi) down; the left child tightens hi, the right tightens lo.
 *   3. Use Long (or nullable Integer) bounds so MIN_VALUE/MAX_VALUE nodes do not break the check.
 *      Alternative: in-order traversal must be strictly increasing.
 *
 * Expected: O(n) time, O(h) space.
 */
public class ValidateBST {
    public boolean isValidBST(TreeNode root) {
        throw new UnsupportedOperationException("TODO");
    }
}

import java.util.*;

public class LowestCommonAncestorTest {
    static final Integer[] BIG = {3, 5, 1, 6, 2, 0, 8, null, null, 7, 4};

    static void lca(String name, Integer[] tree, int p, int q, int expected) {
        TreeNode root = TreeNode.of(tree);
        TreeNode pn = TreeNode.find(root, p), qn = TreeNode.find(root, q), exp = TreeNode.find(root, expected);
        T.check(name, exp, () -> new LowestCommonAncestor().lowestCommonAncestor(root, pn, qn));
    }

    public static void main(String[] args) {
        T.start("LowestCommonAncestor");
        lca("p and q in different subtrees", BIG, 5, 1, 3);
        lca("q is descendant of p", BIG, 5, 4, 5);
        lca("deep same subtree", BIG, 7, 4, 2);
        lca("argument order reversed", BIG, 4, 7, 2);
        lca("root is p", BIG, 3, 8, 3);
        lca("two leaves far apart", BIG, 6, 8, 3);
        lca("two-node tree", new Integer[]{1, 2}, 1, 2, 1);
        lca("left skewed", new Integer[]{1, 2, null, 3, null, 4}, 4, 3, 3);
        T.check("not a BST: values do not guide the search", true, () -> {
            TreeNode root = TreeNode.of(10, 20, 5, 1, 2);  // 20 < ... unordered on purpose
            TreeNode p = TreeNode.find(root, 1), q = TreeNode.find(root, 5);
            return new LowestCommonAncestor().lowestCommonAncestor(root, p, q) == root;
        });
        T.checkWithin("perf: skewed 20k (deep tree)", 2000, true, () -> {
            TreeNode root = new TreeNode(0), cur = root, last = root;
            for (int i = 1; i < 20_000; i++) { cur.left = new TreeNode(i); cur = cur.left; last = cur; }
            TreeNode mid = TreeNode.find(root, 5);
            return new LowestCommonAncestor().lowestCommonAncestor(root, mid, last) == mid;
        });
        T.done();
    }
}

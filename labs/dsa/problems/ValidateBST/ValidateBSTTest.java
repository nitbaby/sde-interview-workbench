import java.util.*;

public class ValidateBSTTest {
    static boolean run(Integer... t) { return new ValidateBST().isValidBST(TreeNode.of(t)); }

    public static void main(String[] args) {
        T.start("ValidateBST");
        T.check("simple valid", true, () -> run(2, 1, 3));
        T.check("right child smaller than root", false, () -> run(5, 1, 4, null, null, 3, 6));
        T.check("empty tree", true, () -> new ValidateBST().isValidBST(null));
        T.check("single node", true, () -> run(1));
        T.check("duplicate in left is invalid", false, () -> run(2, 2, 3));
        T.check("duplicate in right is invalid", false, () -> run(2, 1, 2));
        T.check("grandchild violates ancestor", false, () -> run(10, 5, 15, null, null, 6, 20));
        T.check("left grandchild too large", false, () -> run(5, 4, 6, null, null, 3, 7));
        T.check("deeper valid tree", true, () -> run(8, 3, 10, 1, 6, null, 14, null, null, 4, 7, 13));
        T.check("Integer.MIN_VALUE root with valid right child", true, () -> run(Integer.MIN_VALUE, null, 5));
        T.check("Integer.MAX_VALUE root with valid left child", true, () -> run(Integer.MAX_VALUE, 5));
        T.check("MIN_VALUE as left child of MIN_VALUE is invalid", false, () -> run(Integer.MIN_VALUE, Integer.MIN_VALUE));
        T.check("MAX_VALUE right child of root 0 valid", true, () -> run(0, null, Integer.MAX_VALUE));
        T.checkWithin("perf: skewed valid 50k", 2000, true, () -> {
            TreeNode root = new TreeNode(0), cur = root;
            for (int i = 1; i < 50_000; i++) { cur.right = new TreeNode(i); cur = cur.right; }
            return new ValidateBST().isValidBST(root);
        });
        T.done();
    }
}

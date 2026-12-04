import java.util.*;

public class LevelOrderTest {
    static List<List<Integer>> run(Integer... t) { return new LevelOrder().levelOrder(TreeNode.of(t)); }

    public static void main(String[] args) {
        T.start("LevelOrder");
        T.check("example", List.of(List.of(3), List.of(9, 20), List.of(15, 7)), () -> run(3, 9, 20, null, null, 15, 7));
        T.check("single node", List.of(List.of(1)), () -> run(1));
        T.check("empty tree", List.of(), () -> new LevelOrder().levelOrder(null));
        T.check("left skewed", List.of(List.of(1), List.of(2), List.of(3)), () -> run(1, 2, null, 3));
        T.check("right skewed", List.of(List.of(1), List.of(2), List.of(3)), () -> run(1, null, 2, null, 3));
        T.check("order within level is left to right", List.of(List.of(1), List.of(2, 3), List.of(4, 5, 6, 7)), () -> run(1, 2, 3, 4, 5, 6, 7));
        T.check("negative and duplicate values", List.of(List.of(-1), List.of(-1, 0)), () -> run(-1, -1, 0));
        T.checkWithin("perf: skewed 50k (no recursion)", 1500, 50_000, () -> {
            TreeNode root = new TreeNode(0), cur = root;
            for (int i = 1; i < 50_000; i++) { cur.left = new TreeNode(i); cur = cur.left; }
            return new LevelOrder().levelOrder(root).size();
        });
        T.checkWithin("perf: complete tree 2^17-1", 1500, 17, () -> {
            int n = (1 << 17) - 1;
            Integer[] v = new Integer[n];
            for (int i = 0; i < n; i++) v[i] = i;
            return run(v).size();
        });
        T.done();
    }
}

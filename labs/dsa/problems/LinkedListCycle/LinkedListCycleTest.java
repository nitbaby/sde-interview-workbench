import java.util.*;

public class LinkedListCycleTest {
    /** Builds 0..n-1 and links the tail to index pos (pos < 0 = no cycle). Returns {head, cycleStart}. */
    static ListNode[] build(int n, int pos) {
        if (n == 0) return new ListNode[]{null, null};
        ListNode[] nodes = new ListNode[n];
        for (int i = 0; i < n; i++) nodes[i] = new ListNode(i);
        for (int i = 0; i + 1 < n; i++) nodes[i].next = nodes[i + 1];
        if (pos >= 0) nodes[n - 1].next = nodes[pos];
        return new ListNode[]{nodes[0], pos >= 0 ? nodes[pos] : null};
    }

    static void both(String name, int n, int pos) {
        ListNode[] l = build(n, pos);
        T.check("hasCycle: " + name, pos >= 0, () -> new LinkedListCycle().hasCycle(l[0]));
        T.check("cycleStart: " + name, l[1], () -> new LinkedListCycle().detectCycleStart(l[0]));
    }

    public static void main(String[] args) {
        T.start("LinkedListCycle");
        both("empty", 0, -1);
        both("single node, no cycle", 1, -1);
        both("single node pointing to itself", 1, 0);
        both("two nodes, tail -> head", 2, 0);
        both("two nodes, tail -> itself", 2, 1);
        both("acyclic 6 nodes", 6, -1);
        both("cycle starts in middle", 7, 3);
        both("whole list is a cycle", 10, 0);
        both("cycle at last node", 9, 8);
        both("perf 100k acyclic", 100_000, -1);
        both("perf 100k cycle at 50k", 100_000, 50_000);
        T.done();
    }
}

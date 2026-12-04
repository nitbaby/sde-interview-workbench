import java.util.*;

public class ReverseLinkedListTest {
    static List<Integer> run(int... vals) { return ListNode.toList(new ReverseLinkedList().reverseList(ListNode.of(vals))); }

    public static void main(String[] args) {
        T.start("ReverseLinkedList");
        T.check("example", List.of(5, 4, 3, 2, 1), () -> run(1, 2, 3, 4, 5));
        T.check("two nodes", List.of(2, 1), () -> run(1, 2));
        T.check("single node", List.of(7), () -> run(7));
        T.check("empty list", List.of(), () -> run());
        T.check("duplicates", List.of(1, 1, 2, 2), () -> run(2, 2, 1, 1));
        T.check("reuses nodes (returns old tail as head)", true, () -> {
            ListNode a = ListNode.of(1, 2, 3);
            ListNode tail = a.next.next;
            return new ReverseLinkedList().reverseList(a) == tail;
        });
        T.check("old head terminates the new list", true, () -> {
            ListNode a = ListNode.of(1, 2, 3);
            new ReverseLinkedList().reverseList(a);
            return a.next == null; // old head is now the tail; a cycle here means you forgot to null it
        });
        T.checkWithin("perf 5000 (recursion depth ok)", 1000, 5000, () -> {
            int[] v = new int[5000];
            for (int i = 0; i < v.length; i++) v[i] = i;
            List<Integer> r = run(v);
            return r.get(0) == 4999 && r.get(4999) == 0 ? r.size() : -1;
        });
        T.done();
    }
}

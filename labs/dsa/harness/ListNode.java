import java.util.*;

/** Provided singly linked list node (shared by list problems). Do not edit. */
public class ListNode {
    public int val;
    public ListNode next;

    public ListNode(int val) { this.val = val; }
    public ListNode(int val, ListNode next) { this.val = val; this.next = next; }

    /** Builds a list 1->2->3 from values; returns null for empty input. */
    public static ListNode of(int... vals) {
        ListNode dummy = new ListNode(0), cur = dummy;
        for (int v : vals) { cur.next = new ListNode(v); cur = cur.next; }
        return dummy.next;
    }

    /** Values as a list (guards against cycles with a length cap). */
    public static List<Integer> toList(ListNode head) {
        List<Integer> out = new ArrayList<>();
        int guard = 0;
        for (ListNode n = head; n != null; n = n.next) {
            out.add(n.val);
            if (++guard > 1_000_000) throw new IllegalStateException("list has a cycle or is absurdly long");
        }
        return out;
    }

    @Override public String toString() { return toList(this).toString(); }
}

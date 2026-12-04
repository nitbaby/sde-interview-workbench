import java.util.*;

/**
 * Day 2 SOLUTION: LRU cache by hand (HashMap + doubly linked list with sentinels).
 * Run:  java LRUCache.java      (exit code 0 = all checks pass)
 *
 * Both get and put must be O(1). Most-recently-used lives next to head; least-recently-used next to tail.
 */
public class LRUCache {

    private static final class Node {
        final int k; int v; Node prev, next;
        Node(int k, int v) { this.k = k; this.v = v; }
    }

    private final Map<Integer, Node> map = new HashMap<>();
    private final Node head = new Node(0, 0), tail = new Node(0, 0);   // sentinels: no null checks needed
    private final int cap;

    LRUCache(int cap) {
        if (cap <= 0) throw new IllegalArgumentException("capacity must be > 0");
        this.cap = cap;
        head.next = tail;
        tail.prev = head;
    }

    int get(int k) {
        Node n = map.get(k);
        if (n == null) return -1;
        unlink(n); addFront(n);                 // refresh recency
        return n.v;
    }

    void put(int k, int v) {
        Node n = map.get(k);
        if (n != null) { n.v = v; unlink(n); addFront(n); return; }
        if (map.size() == cap) {                // evict LRU: the node before the tail sentinel
            Node lru = tail.prev;
            unlink(lru);
            map.remove(lru.k);                  // forgetting this is the classic bug
        }
        n = new Node(k, v);
        map.put(k, n);
        addFront(n);
    }

    int size() { return map.size(); }

    /** Keys from most to least recently used (used by the checks). */
    List<Integer> keysMruFirst() {
        List<Integer> out = new ArrayList<>();
        for (Node n = head.next; n != tail; n = n.next) out.add(n.k);
        return out;
    }

    private void unlink(Node n) { n.prev.next = n.next; n.next.prev = n.prev; }
    private void addFront(Node n) { n.next = head.next; n.prev = head; head.next.prev = n; head.next = n; }

    // ---------------------------------------------------------------- checks
    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        LRUCache c = new LRUCache(2);
        c.put(1, 1); c.put(2, 2);
        check("get(1) == 1", c.get(1) == 1);
        c.put(3, 3);                                   // evicts 2 (LRU), because get(1) refreshed 1
        check("get(2) == -1 after eviction (get refreshes recency)", c.get(2) == -1);
        c.put(4, 4);                                   // evicts 1
        check("get(1) == -1 after second eviction", c.get(1) == -1);
        check("get(3) == 3 and get(4) == 4", c.get(3) == 3 && c.get(4) == 4);
        check("size never exceeds capacity (2)", c.size() == 2);

        LRUCache u = new LRUCache(2);
        u.put(1, 10); u.put(2, 20); u.put(1, 11);       // update refreshes key 1 -> 2 is now LRU
        u.put(3, 30);
        check("update overwrites value", u.get(1) == 11);
        check("update refreshes recency (2 evicted, not 1)", u.get(2) == -1);

        LRUCache o = new LRUCache(3);
        o.put(1, 1); o.put(2, 2); o.put(3, 3); o.get(1); o.get(2);
        check("order is MRU first: [2, 1, 3]", o.keysMruFirst().equals(List.of(2, 1, 3)));

        LRUCache one = new LRUCache(1);
        one.put(1, 1); one.put(2, 2);
        check("capacity 1 works", one.get(1) == -1 && one.get(2) == 2 && one.size() == 1);

        LRUCache big = new LRUCache(1000);
        for (int i = 0; i < 100_000; i++) big.put(i, i);
        check("100k puts stay bounded at 1000", big.size() == 1000 && big.get(99_999) == 99_999 && big.get(0) == -1);

        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

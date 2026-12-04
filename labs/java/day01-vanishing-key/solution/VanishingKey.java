import java.util.*;

/**
 * Day 1 lab: the vanishing HashMap key.
 * Run:  java VanishingKey.java      (exit code 0 = all checks pass)
 */
public class VanishingKey {

    static class Point {
        int x, y;
        Point(int x, int y) { this.x = x; this.y = y; }

        @Override public boolean equals(Object o) {
            return o instanceof Point p && p.x == x && p.y == y;
        }

        @Override public int hashCode() { return Objects.hash(x, y); }
    }

    record SafePoint(int x, int y) {}   // records generate equals/hashCode/toString and are immutable

    /**
     * Solution for TODO 3: use a SafePoint key instead of a mutable Point.
     * Put new SafePoint(1, 2) -> "home" into a HashMap, then "move" the point by creating
     * a NEW record (there is no setter), and return map.get(new SafePoint(1, 2)).
     * Expected result: "home" (the key can't be corrupted).
     */
    static String lookupWithRecordKey() {
        Map<SafePoint, String> m = new HashMap<>();
        SafePoint p = new SafePoint(1, 2);
        m.put(p, "home");
        p = new SafePoint(99, 2);          // "mutation" = new value; the old key object is untouched
        return m.get(new SafePoint(1, 2));
    }

    static int failures = 0;
    static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    public static void main(String[] args) {
        Map<Point, String> map = new HashMap<>();
        Point p = new Point(1, 2);
        map.put(p, "home");

        String viaEqualCopy = map.get(new Point(1, 2));
        System.out.println("get(new Point(1,2)) = " + viaEqualCopy);
        check("equal-but-distinct key finds the entry (needs hashCode)", "home".equals(viaEqualCopy));
        check("containsKey(same instance)", map.containsKey(p));

        // Mutating a key after insertion: the entry stays in the OLD bucket.
        p.x = 99;
        System.out.println("after p.x = 99: get(p) = " + map.get(p) + ", size = " + map.size());
        // Explain aloud why get(p) is null although size()==1.
        check("mutated key is unreachable (get returns null) but size is still 1",
              map.get(p) == null && map.size() == 1);
        check("old coordinates also miss: equals() now fails (x differs)",
              map.get(new Point(1, 2)) == null);

        String viaRecord = lookupWithRecordKey();
        System.out.println("record key lookup = " + viaRecord);
        check("record key stays reachable", "home".equals(viaRecord));

        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}

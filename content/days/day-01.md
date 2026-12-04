---
{
  "day": 1, "week": 1,
  "title": "Java OOP, equals/hashCode & Big-O + hashing",
  "summary": "Set up your toolchain, nail the object contract and HashMap internals, and start the DSA habit with hash-map problems.",
  "quiz": "java",
  "labs": [
    {"label": "Vanishing HashMap key (equals/hashCode)", "path": "labs/java/day01-vanishing-key"},
    {"label": "TwoSum, GroupAnagrams", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "HashMap Javadoc (Java 21)", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html", "kind": "docs"},
    {"label": "Object.hashCode / equals contract", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Object.html", "kind": "docs"},
    {"label": "Effective Java (Bloch), items on equals/hashCode", "url": "https://www.oreilly.com/library/view/effective-java/9780134686097/", "kind": "book"},
    {"label": "Big-O Cheat Sheet", "url": "https://www.bigocheatsheet.com/", "kind": "article"},
    {"label": "NeetCode roadmap (pattern order)", "url": "https://neetcode.io/roadmap", "kind": "course"}
  ],
  "tasks": [
    { "title": "Setup: JDK 21, IDE, Maven/Gradle, Git; create the TripDesk repo", "track": "java", "type": "hands-on", "minutes": 30 },
    { "title": "Java OOP refresh: SOLID, immutability, equals/hashCode contract", "track": "java", "type": "learn", "minutes": 45, "links": [{ "label": "Effective Java items 10-11", "url": "https://www.oreilly.com/library/view/effective-java/9780134686097/" }] },
    { "title": "Lab: break and fix a HashMap key (mutable key, missing hashCode)", "track": "java", "type": "hands-on", "minutes": 30 },
    { "title": "Big-O cheat sheet + hash map patterns", "track": "dsa", "type": "learn", "minutes": 20 },
    { "title": "Solve Two Sum, Valid Anagram, Group Anagrams", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Two Sum", "url": "https://leetcode.com/problems/two-sum/" }, { "label": "Group Anagrams", "url": "https://leetcode.com/problems/group-anagrams/" }] }
  ]
}
---
## Why this matters in interviews
"What happens if you override `equals` but not `hashCode`?" is a classic opener. Senior interviewers use it to probe whether you understand *how* `HashMap` works, not just that it does.

## The contract
1. If `a.equals(b)` then `a.hashCode() == b.hashCode()` (the reverse need not hold).
2. `equals` must be reflexive, symmetric, transitive, consistent, and `equals(null)` is false.
3. Never use fields that change after insertion in `hashCode` for objects used as map keys.

## HashMap internals (Java 8+)
- Array of buckets; index = `(n-1) & (h ^ (h >>> 16))`.
- Collisions: linked list; converts to a **red-black tree** at 8 entries per bucket (and table size ≥ 64), back to list at 6.
- Resize when `size > capacity * 0.75`: capacity doubles; entries are split into "stay" and "move by oldCap" halves.
- Not thread-safe. `ConcurrentHashMap` uses CAS + per-bin locking (not a single lock).

## Hands-on lab: the vanishing key
```java
import java.util.*;

public class VanishingKey {
    static class Point {
        int x, y;
        Point(int x, int y) { this.x = x; this.y = y; }
        @Override public boolean equals(Object o) {
            return o instanceof Point p && p.x == x && p.y == y;
        }
        // hashCode deliberately missing!
    }

    public static void main(String[] args) {
        Map<Point, String> map = new HashMap<>();
        Point p = new Point(1, 2);
        map.put(p, "home");
        System.out.println(map.get(new Point(1, 2)));   // expected: home. actual: ?
        System.out.println(map.containsKey(p));          // ?

        p.x = 99;                                        // mutate key (after adding hashCode)
        System.out.println(map.get(p));                  // ?
    }
}
```
**Your tasks**
1. Run it. Explain the first `null` in one sentence.
2. Add `hashCode()` using `Objects.hash(x, y)`. Re-run and note which lines change.
3. Mutate the key again. Why does the entry become unreachable even though `map.size()` is still 1?
4. Rewrite `Point` as a `record Point(int x, int y)`. What disappeared?

## DSA: the hash map pattern
Trade space for time: store what you've seen so the answer to "have I seen the complement?" is O(1).

```java
public int[] twoSum(int[] nums, int target) {
    Map<Integer, Integer> seen = new HashMap<>();      // value -> index
    for (int i = 0; i < nums.length; i++) {
        Integer j = seen.get(target - nums[i]);
        if (j != null) return new int[] { j, i };
        seen.put(nums[i], i);
    }
    throw new IllegalArgumentException("no solution");
}
```
**Complexity**: O(n) time, O(n) space. Always state both out loud.

| Structure | Access | Search | Insert | Delete |
|---|---|---|---|---|
| Array | O(1) | O(n) | O(n) | O(n) |
| HashMap (avg) | n/a | O(1) | O(1) | O(1) |
| TreeMap | n/a | O(log n) | O(log n) | O(log n) |
| ArrayList append | O(1) amortized | O(n) | | |

## Interview questions to answer aloud
- Why is `String` a good `HashMap` key?
- What's the worst case of `HashMap.get` and when did it improve?
- `HashMap` vs `Hashtable` vs `ConcurrentHashMap` vs `Collections.synchronizedMap`?

## DSA habit (every day)
Use the **UMPIRE** loop: Understand, Match pattern, Plan, Implement, Review, Evaluate (complexity). Spend the first 5 minutes asking clarifying questions even when practising alone.

---
{
  "day": 2, "week": 1,
  "title": "Collections deep-dive, generics & two pointers",
  "summary": "Know what each collection costs, how fail-fast iterators work, and how generics erase. Practice two pointers and sliding window.",
  "quiz": "java",
  "labs": [
    {"label": "LRU cache from scratch", "path": "labs/java/day02-lru-cache"},
    {"label": "Generics & PECS", "path": "labs/java/day02-pecs-generics"},
    {"label": "3Sum", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Java Collections Framework overview", "url": "https://docs.oracle.com/en/java/javase/21/core/java-collections-framework.html", "kind": "docs"},
    {"label": "LinkedHashMap Javadoc (access order / removeEldestEntry)", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/LinkedHashMap.html", "kind": "docs"},
    {"label": "The Java Tutorials: Generics", "url": "https://docs.oracle.com/javase/tutorial/java/generics/index.html", "kind": "docs"},
    {"label": "LeetCode 146: LRU Cache", "url": "https://leetcode.com/problems/lru-cache/", "kind": "practice"}
  ],
  "tasks": [
    { "title": "Collections: ArrayList vs LinkedList, ArrayDeque, PriorityQueue, TreeMap, LinkedHashMap (LRU)", "track": "java", "type": "learn", "minutes": 50 },
    { "title": "Lab: implement an LRU cache with LinkedHashMap, then by hand (HashMap + doubly linked list)", "track": "java", "type": "hands-on", "minutes": 45 },
    { "title": "Generics: type erasure, wildcards (PECS), bounded types", "track": "java", "type": "learn", "minutes": 25 },
    { "title": "Two pointers: Valid Palindrome, 3Sum, Container With Most Water", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "3Sum", "url": "https://leetcode.com/problems/3sum/" }, { "label": "Container With Most Water", "url": "https://leetcode.com/problems/container-with-most-water/" }] }
  ]
}
---
## Collections cost model
| Need | Use | Why |
|---|---|---|
| Random access, append | `ArrayList` | contiguous array; amortized O(1) add |
| Queue/stack | `ArrayDeque` | faster than `LinkedList`, no per-node allocation |
| Insert in the middle via iterator | `LinkedList` (rare) | O(1) once positioned, but cache-unfriendly |
| Smallest/largest first | `PriorityQueue` | binary heap; offer/poll O(log n), peek O(1) |
| Sorted keys, range queries | `TreeMap` | red-black tree; `floorKey`, `subMap` |
| Insertion/access order | `LinkedHashMap` | `accessOrder=true` gives LRU |
| Fixed membership | `Set.of`, `List.of` | immutable; throws on null |

**Fail-fast iterators**: modifying a collection while iterating throws `ConcurrentModificationException` (detected through `modCount`). Fix with `Iterator.remove()` or `removeIf`. For concurrent use choose `CopyOnWriteArrayList` or concurrent collections.

## Lab: LRU cache in 10 lines
```java
class LRU<K, V> extends LinkedHashMap<K, V> {
    private final int cap;
    LRU(int cap) { super(16, 0.75f, true); this.cap = cap; }   // true = access order
    @Override protected boolean removeEldestEntry(Map.Entry<K, V> e) { return size() > cap; }
}
```
Now the interview version (they will ask you to do it without `LinkedHashMap`):
```java
class LRUCache {
    private class Node { int k, v; Node prev, next; Node(int k, int v) { this.k = k; this.v = v; } }
    private final Map<Integer, Node> map = new HashMap<>();
    private final Node head = new Node(0, 0), tail = new Node(0, 0);   // sentinels
    private final int cap;

    LRUCache(int cap) { this.cap = cap; head.next = tail; tail.prev = head; }

    int get(int k) {
        Node n = map.get(k);
        if (n == null) return -1;
        unlink(n); addFront(n);
        return n.v;
    }
    void put(int k, int v) {
        Node n = map.get(k);
        if (n != null) { n.v = v; unlink(n); addFront(n); return; }
        if (map.size() == cap) { Node lru = tail.prev; unlink(lru); map.remove(lru.k); }
        n = new Node(k, v); map.put(k, n); addFront(n);
    }
    private void unlink(Node n) { n.prev.next = n.next; n.next.prev = n.prev; }
    private void addFront(Node n) { n.next = head.next; n.prev = head; head.next.prev = n; head.next = n; }
}
```
**Stretch**: make it thread-safe. Compare `synchronized` methods, a `ReentrantReadWriteLock` (careful: `get` mutates order!), and sharding.

## Generics in one page
- **Type erasure**: `List<String>` and `List<Integer>` are the same class at runtime; so no `new T[]`, no `instanceof List<String>`.
- **PECS**: *Producer Extends, Consumer Super*. `void copy(List<? extends T> src, List<? super T> dst)`.
- Arrays are covariant (runtime `ArrayStoreException`), generics are invariant. That's why `List<Object> = new ArrayList<String>()` is illegal.

## Two pointers pattern
Use when the input is sorted or you're comparing from both ends/shrinking a window.
```java
// 3Sum: sort, fix i, then two pointers
List<List<Integer>> res = new ArrayList<>();
Arrays.sort(nums);
for (int i = 0; i < nums.length - 2; i++) {
    if (i > 0 && nums[i] == nums[i - 1]) continue;       // skip duplicate anchors
    int l = i + 1, r = nums.length - 1;
    while (l < r) {
        int sum = nums[i] + nums[l] + nums[r];
        if (sum == 0) {
            res.add(List.of(nums[i], nums[l], nums[r]));
            while (l < r && nums[l] == nums[l + 1]) l++;
            while (l < r && nums[r] == nums[r - 1]) r--;
            l++; r--;
        } else if (sum < 0) l++; else r--;
    }
}
```
O(n²) time, O(1) extra space (excluding output). Why can't you beat O(n²) simply? State your reasoning.

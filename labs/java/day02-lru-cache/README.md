# Day 2: LRU cache from scratch

**Goal:** implement an O(1) LRU cache with a `HashMap` plus a hand-written doubly linked list (the interview version).

Run: `java LRUCache.java` (JDK 21). Fails (exit 1) until `get`/`put` are implemented.

## Tasks
1. Implement `get`: lookup, move node to the front, return value or -1.
2. Implement `put`: update-and-refresh, or evict `tail.prev` (remove from list **and** map) when full, then insert at front.
3. Add the two private helpers (`unlink`, `addFront`). Why do sentinels remove all the null checks?
4. Stretch: write the 10-line `LinkedHashMap(16, 0.75f, true)` + `removeEldestEntry` version and run the same checks. Then discuss making it thread-safe (`synchronized`, why a read-write lock is wrong because `get` mutates order, sharding).

## What you should observe
Starter: every check FAILs. Solution: all 10 checks PASS, including 100k puts staying bounded at 1000 entries and the order list `[2, 1, 3]`.

Reference: `solution/LRUCache.java`.

## Say aloud
"Why a doubly (not singly) linked list? Why store the key in the node?" (O(1) unlink needs `prev`; eviction needs the key to remove from the map.)

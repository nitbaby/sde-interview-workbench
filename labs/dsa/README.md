# DSA practice labs

Implement the method in a starter file, run the local tests, get instant PASS/FAIL. No LeetCode account, no dependencies besides a JDK.

## Run

Requires JDK 17+ (`java -version`; on macOS: `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`).

```bash
cd labs/dsa
./run.sh TwoSum                # your starter: problems/TwoSum/TwoSum.java
./run.sh TwoSum --solution     # reference solution (peek only after you tried)
./run.sh all                   # summary table: SOLVED / FAILING / UNSOLVED for every problem
./run.sh all --solution        # sanity check: all reference solutions pass
./run.sh list
```

Each test has a 2 s timeout (infinite loops are reported as FAIL, not hangs). `TODO` means the stub is still `throw new UnsupportedOperationException("TODO")`. Do not edit `harness/` or `*Test.java`. `ListNode` and `TreeNode` are provided in `harness/`.

## UMPIRE (say it aloud in interviews)

1. **U**nderstand: restate, ask about constraints, empty input, duplicates, negatives.
2. **M**atch: which pattern does it smell like (window, heap, BFS, DP...)?
3. **P**lan: outline the approach and walk one example by hand before coding.
4. **I**mplement: clean code, meaningful names, one idea per block.
5. **R**eview: dry-run examples and edge cases; fix off-by-ones.
6. **E**valuate: state time and space complexity, then discuss optimizations/trade-offs.

## Problems

Each starter has the statement, constraints, examples, a 3-step hint ladder and the expected complexity. Open hints one at a time.

| Problem | Pattern | Difficulty | Plan day | LeetCode (slug) |
|---|---|---|---|---|
| TwoSum | hash map | Easy | 1 | Two Sum (`two-sum`) |
| GroupAnagrams | hash map, canonical key | Medium | 1 | Group Anagrams (`group-anagrams`) |
| ThreeSum | sort + two pointers | Medium | 2 | 3Sum (`3sum`) |
| LongestSubstringNoRepeat | sliding window | Medium | 3 | Longest Substring Without Repeating Characters (`longest-substring-without-repeating-characters`) |
| DailyTemperatures | monotonic stack | Medium | 4 | Daily Temperatures (`daily-temperatures`) |
| ReverseLinkedList | linked list | Easy | 5 | Reverse Linked List (`reverse-linked-list`) |
| LinkedListCycle | fast/slow pointers | Easy/Medium | 5 | Linked List Cycle I/II (`linked-list-cycle`, `linked-list-cycle-ii`) |
| MinEatingSpeed | binary search on answer | Medium | 6 | Koko Eating Bananas (`koko-eating-bananas`) |
| LevelOrder | tree BFS | Medium | 8 | Binary Tree Level Order Traversal (`binary-tree-level-order-traversal`) |
| LowestCommonAncestor | tree DFS | Medium | 8 | Lowest Common Ancestor of a Binary Tree (`lowest-common-ancestor-of-a-binary-tree`) |
| ValidateBST | tree DFS with bounds | Medium | 9 | Validate Binary Search Tree (`validate-binary-search-tree`) |
| TopKFrequent | heap / buckets | Medium | 10 | Top K Frequent Elements (`top-k-frequent-elements`) |
| NumberOfIslands | grid DFS/BFS | Medium | 11 | Number of Islands (`number-of-islands`) |
| CourseSchedule | topological sort | Medium | 12 | Course Schedule (`course-schedule`) |
| RedundantConnection | union-find | Medium | 12 | Redundant Connection (`redundant-connection`) |
| Subsets | backtracking | Medium | 13 | Subsets (`subsets`) |
| CoinChange | 1-D DP | Medium | 15 | Coin Change (`coin-change`) |
| LongestCommonSubsequence | 2-D DP | Medium | 16 | Longest Common Subsequence (`longest-common-subsequence`) |
| MergeIntervals | intervals, sort | Medium | 17 | Merge Intervals (`merge-intervals`) |
| MeetingRoomsII | intervals + heap | Medium | 17 | Meeting Rooms II (`meeting-rooms-ii`) |
| Trie | trie | Medium | 18 | Implement Trie (Prefix Tree) (`implement-trie-prefix-tree`) |

URL pattern: `https://leetcode.com/problems/<slug>/`. Days 7, 14, 19, 20, 22, 30 are review/mock days: redo problems from this table from memory, timed.

## How to practice

1. Attempt first: 20-25 minutes, no hints, no solution. Write the brute force, then improve it.
2. Run the tests; read the failing case and fix. Use one hint at a time only when stuck.
3. When green, state the complexity out loud, then read `solution/` and compare approaches and edge-case handling.
4. A few days later, redo it from a blank stub (reset by copying the stub from git history or rewriting it) and try to beat your time.

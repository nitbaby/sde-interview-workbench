import java.util.*;

/*
 * LINKED LIST CYCLE  (pattern: fast/slow pointers, Floyd)
 * LeetCode: "Linked List Cycle" https://leetcode.com/problems/linked-list-cycle/
 *      and  "Linked List Cycle II" https://leetcode.com/problems/linked-list-cycle-ii/
 *
 * Two methods, both on the provided ListNode (harness/ListNode.java):
 *   hasCycle(head)         -> true if following next pointers ever loops.
 *   detectCycleStart(head) -> the node where the cycle begins, or null if no cycle.
 *
 * Constraints: 0 <= length <= 100_000. You must not modify the list.
 *
 * Examples:
 *   3->2->0->-4 and -4.next = node(2)  -> hasCycle true, start = node(2)
 *   1->2 (no cycle)                    -> false, null
 *
 * Hints:
 *   1. A HashSet of visited nodes works (O(n) space). Can you do O(1) space?
 *   2. Move slow by 1 and fast by 2. If there is a cycle they meet; if fast hits null there is none.
 *   3. For the start: after they meet, reset one pointer to head; advance both by 1; they meet at the cycle start.
 *
 * Expected: O(n) time, O(1) space.
 */
public class LinkedListCycle {
    public boolean hasCycle(ListNode head) {
        throw new UnsupportedOperationException("TODO");
    }

    public ListNode detectCycleStart(ListNode head) {
        throw new UnsupportedOperationException("TODO");
    }
}

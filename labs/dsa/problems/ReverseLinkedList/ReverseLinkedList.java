import java.util.*;

/*
 * REVERSE LINKED LIST  (pattern: linked list, pointer rewiring)
 * LeetCode: "Reverse Linked List"  https://leetcode.com/problems/reverse-linked-list/
 *
 * Reverse a singly linked list and return the new head. ListNode is provided in
 * harness/ListNode.java (fields: val, next; helpers ListNode.of(...), toList).
 *
 * Constraints: 0 <= length <= 5000 in tests; also try it recursively and iteratively.
 *
 * Examples:
 *   1->2->3->4->5 -> 5->4->3->2->1
 *   null          -> null
 *
 * Hints:
 *   1. Walk the list; for each node you need to point it backwards.
 *   2. Track prev (initially null) and cur. Save cur.next BEFORE you overwrite it.
 *   3. Loop: next = cur.next; cur.next = prev; prev = cur; cur = next. Return prev.
 *
 * Expected: O(n) time, O(1) extra space (iterative).
 */
public class ReverseLinkedList {
    public ListNode reverseList(ListNode head) {
        throw new UnsupportedOperationException("TODO");
    }
}

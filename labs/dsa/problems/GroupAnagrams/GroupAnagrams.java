import java.util.*;

/*
 * GROUP ANAGRAMS  (pattern: hash map with canonical key)
 * LeetCode: "Group Anagrams"  https://leetcode.com/problems/group-anagrams/
 *
 * Group the strings so that all anagrams are together. Group order and order
 * inside a group do not matter (the tests ignore both).
 *
 * Constraints: 1 <= strs.length <= 10_000, 0 <= strs[i].length <= 100, lowercase a-z.
 *
 * Examples:
 *   ["eat","tea","tan","ate","nat","bat"] -> [["bat"],["nat","tan"],["ate","eat","tea"]]
 *   [""]  -> [[""]]
 *
 * Hints:
 *   1. What do two anagrams have in common that you can compute per word?
 *   2. Sorting the characters gives a canonical key ("eat" and "tea" -> "aet").
 *   3. Faster key: a 26-count signature. Map<key, List<String>> then return values().
 *
 * Expected: O(n * k log k) with sorted keys, or O(n * k) with count keys; O(n * k) space.
 */
public class GroupAnagrams {
    public List<List<String>> groupAnagrams(String[] strs) {
        throw new UnsupportedOperationException("TODO");
    }
}

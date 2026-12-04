import java.util.*;

/*
 * LONGEST SUBSTRING WITHOUT REPEATING CHARACTERS  (pattern: sliding window)
 * LeetCode: "Longest Substring Without Repeating Characters"
 *           https://leetcode.com/problems/longest-substring-without-repeating-characters/
 *
 * Return the length of the longest substring of s that contains no repeated character.
 * (Substring = contiguous; not a subsequence.)
 *
 * Constraints: 0 <= s.length() <= 50_000; s is any ASCII characters.
 *
 * Examples:
 *   "abcabcbb" -> 3  ("abc")
 *   "bbbbb"    -> 1
 *   "pwwkew"   -> 3  ("wke")
 *   ""         -> 0
 *
 * Hints:
 *   1. Keep a window [left, right] that always has unique characters.
 *   2. When s[right] is already in the window, move left forward until it is not.
 *   3. Faster: store last index of each char; on a repeat jump left to max(left, last+1).
 *
 * Expected: O(n) time, O(min(n, alphabet)) space.
 */
public class LongestSubstringNoRepeat {
    public int lengthOfLongestSubstring(String s) {
        throw new UnsupportedOperationException("TODO");
    }
}

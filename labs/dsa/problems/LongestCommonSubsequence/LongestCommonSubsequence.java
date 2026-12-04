import java.util.*;

/*
 * LONGEST COMMON SUBSEQUENCE  (pattern: 2-D dynamic programming)
 * LeetCode: "Longest Common Subsequence"
 *           https://leetcode.com/problems/longest-common-subsequence/
 *
 * Return the length of the longest subsequence common to both strings. A subsequence
 * keeps relative order but need not be contiguous. Return 0 if there is none.
 *
 * Constraints: 0 <= a.length(), b.length() <= 1000 in tests (so O(n*m) is 1e6 cells).
 *
 * Examples:
 *   "abcde", "ace" -> 3 ("ace")
 *   "abc",   "abc" -> 3
 *   "abc",   "def" -> 0
 *
 * Hints:
 *   1. Let dp[i][j] = LCS of the first i chars of a and first j chars of b.
 *   2. If a[i-1] == b[j-1], dp[i][j] = dp[i-1][j-1] + 1.
 *   3. Otherwise dp[i][j] = max(dp[i-1][j], dp[i][j-1]). Row/column 0 are 0. Only the previous row is needed for O(m) space.
 *
 * Expected: O(n*m) time, O(n*m) space (O(min(n,m)) with rolling rows).
 */
public class LongestCommonSubsequence {
    public int longestCommonSubsequence(String a, String b) {
        throw new UnsupportedOperationException("TODO");
    }
}

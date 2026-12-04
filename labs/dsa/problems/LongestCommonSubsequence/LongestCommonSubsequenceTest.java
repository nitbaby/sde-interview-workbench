import java.util.*;

public class LongestCommonSubsequenceTest {
    static int run(String a, String b) { return new LongestCommonSubsequence().longestCommonSubsequence(a, b); }

    /** Independent reference: try every subsequence of a (<= 12 chars) against b. */
    static int brute(String a, String b) {
        int best = 0;
        for (int mask = 0; mask < (1 << a.length()); mask++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < a.length(); i++) if ((mask >> i & 1) == 1) sb.append(a.charAt(i));
            if (sb.length() > best && isSub(sb, b)) best = sb.length();
        }
        return best;
    }
    static boolean isSub(CharSequence s, String t) {
        int i = 0;
        for (int j = 0; j < t.length() && i < s.length(); j++) if (s.charAt(i) == t.charAt(j)) i++;
        return i == s.length();
    }

    public static void main(String[] args) {
        T.start("LongestCommonSubsequence");
        T.check("example", 3, () -> run("abcde", "ace"));
        T.check("identical", 3, () -> run("abc", "abc"));
        T.check("no overlap", 0, () -> run("abc", "def"));
        T.check("first empty", 0, () -> run("", "abc"));
        T.check("second empty", 0, () -> run("abc", ""));
        T.check("both empty", 0, () -> run("", ""));
        T.check("order matters", 1, () -> run("abc", "cba"));
        T.check("repeated chars", 4, () -> run("aabbaa", "abba"));
        T.check("subsequence is not substring", 4, () -> run("axbyczd", "abcd"));
        T.check("single char match", 1, () -> run("a", "xxaxx"));
        T.check("bdcaba / bcbdab", 4, () -> run("abcbdab", "bdcaba"));
        for (int s = 1; s <= 5; s++) {
            String a = rand(s, 10), b = rand(s + 100, 14);
            T.check("random vs brute force #" + s, brute(a, b), () -> run(a, b));
        }
        T.checkWithin("perf 1000x1000 identical", 1500, 1000, () -> run("x".repeat(1000), "x".repeat(1000)));
        T.checkWithin("perf 1000x1000 alternating", 1500, 999, () -> run("ab".repeat(500), "ba".repeat(500)));
        T.done();
    }

    static String rand(long seed, int n) {
        Random r = new Random(seed);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append((char) ('a' + r.nextInt(3)));
        return sb.toString();
    }
}

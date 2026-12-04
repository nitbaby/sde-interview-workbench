import java.util.*;

public class LongestSubstringNoRepeatTest {
    static int run(String s) { return new LongestSubstringNoRepeat().lengthOfLongestSubstring(s); }

    static int brute(String s) {
        int best = 0;
        for (int i = 0; i < s.length(); i++) {
            Set<Character> seen = new HashSet<>();
            for (int j = i; j < s.length() && seen.add(s.charAt(j)); j++) best = Math.max(best, j - i + 1);
        }
        return best;
    }

    public static void main(String[] args) {
        T.start("LongestSubstringNoRepeat");
        T.check("abcabcbb", 3, () -> run("abcabcbb"));
        T.check("bbbbb", 1, () -> run("bbbbb"));
        T.check("pwwkew", 3, () -> run("pwwkew"));
        T.check("empty", 0, () -> run(""));
        T.check("single char", 1, () -> run("a"));
        T.check("all unique", 5, () -> run("abcde"));
        T.check("space and symbols", 3, () -> run("ab ab"));
        T.check("repeat of a char before window start (abba)", 2, () -> run("abba"));
        T.check("tmmzuxt", 5, () -> run("tmmzuxt"));
        T.check("dvdf", 3, () -> run("dvdf"));
        for (long seed = 1; seed <= 3; seed++) {
            final long sd = seed;
            String s = rand(sd, 40, 5);
            T.check("random vs brute force #" + seed, brute(s), () -> run(s));
        }
        T.checkWithin("perf 50k (all same letter)", 1000, 1, () -> run("a".repeat(50_000)));
        T.checkWithin("perf 50k (ascii cycle)", 1000, 95, () -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 50_000; i++) sb.append((char) (32 + i % 95));
            return run(sb.toString());
        });
        T.done();
    }

    static String rand(long seed, int n, int alpha) {
        Random r = new Random(seed);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append((char) ('a' + r.nextInt(alpha)));
        return sb.toString();
    }
}

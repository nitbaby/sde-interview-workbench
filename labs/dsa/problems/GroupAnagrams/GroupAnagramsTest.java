import java.util.*;

public class GroupAnagramsTest {
    static Object run(String... in) {
        return T.canon(new GroupAnagrams().groupAnagrams(in));
    }

    public static void main(String[] args) {
        T.start("GroupAnagrams");
        T.check("example 1", T.canonOf(new String[]{"bat"}, new String[]{"nat", "tan"}, new String[]{"ate", "eat", "tea"}),
                () -> run("eat", "tea", "tan", "ate", "nat", "bat"));
        T.check("single empty string", T.canonOf(new String[]{""}), () -> run(""));
        T.check("single word", T.canonOf(new String[]{"a"}), () -> run("a"));
        T.check("multiple empty strings group together", T.canonOf(new String[]{"", ""}, new String[]{"a"}), () -> run("", "a", ""));
        T.check("no anagrams", T.canonOf(new String[]{"abc"}, new String[]{"abd"}, new String[]{"ab"}), () -> run("abc", "abd", "ab"));
        T.check("same word repeated", T.canonOf(new String[]{"aa", "aa", "aa"}), () -> run("aa", "aa", "aa"));
        T.check("different lengths do not mix", T.canonOf(new String[]{"ab", "ba"}, new String[]{"aab"}, new String[]{"abb"}), () -> run("ab", "ba", "aab", "abb"));
        T.checkWithin("perf 10k words of length 100", 1500, 26, () -> {
            String[] w = new String[10_000];
            for (int i = 0; i < w.length; i++) {
                char[] c = new char[100];
                for (int j = 0; j < 100; j++) c[j] = (char) ('a' + (i + j) % 26); // 26 distinct shifts -> 26 groups
                w[i] = new String(c);
            }
            return new GroupAnagrams().groupAnagrams(w).size();
        });
        T.done();
    }
}

import java.util.*;

public class TrieTest {
    public static void main(String[] args) {
        T.start("Trie");
        T.check("classic sequence", List.of(true, false, true, true), () -> {
            Trie t = new Trie();
            t.insert("apple");
            return List.of(t.search("apple"), t.search("app"), t.startsWith("app"), tAfterInsert(t));
        });
        T.check("search distinguishes word from prefix", List.of(false, true), () -> {
            Trie t = new Trie();
            t.insert("hello");
            return List.of(t.search("hell"), t.startsWith("hell"));
        });
        T.check("missing words", List.of(false, false, false), () -> {
            Trie t = new Trie();
            t.insert("cat");
            return List.of(t.search("car"), t.startsWith("d"), t.search("cats"));
        });
        T.check("empty trie", List.of(false, false, true), () -> {
            Trie t = new Trie();
            return List.of(t.search("a"), t.startsWith("a"), t.startsWith(""));
        });
        T.check("word that is prefix of another", List.of(true, true, true), () -> {
            Trie t = new Trie();
            t.insert("app"); t.insert("apple");
            return List.of(t.search("app"), t.search("apple"), t.startsWith("appl"));
        });
        T.check("insert is idempotent", List.of(true, 1), () -> {
            Trie t = new Trie();
            t.insert("go"); t.insert("go"); t.insert("go");
            return List.of(t.search("go"), t.countWordsWithPrefix("g"));
        });
        T.check("countWordsWithPrefix", List.of(3, 1, 1, 0, 4), () -> {
            Trie t = new Trie();
            for (String w : new String[]{"car", "card", "care", "dog"}) t.insert(w);
            return List.of(t.countWordsWithPrefix("car"), t.countWordsWithPrefix("card"), t.countWordsWithPrefix("care"),
                    t.countWordsWithPrefix("x"), t.countWordsWithPrefix(""));
        });
        T.check("count includes the word equal to the prefix", 2, () -> {
            Trie t = new Trie();
            t.insert("app"); t.insert("apple");
            return t.countWordsWithPrefix("app");
        });
        T.check("empty word", List.of(false, true), () -> {
            Trie t = new Trie();
            boolean before = t.search("");
            t.insert("");
            return List.of(before, t.search(""));
        });
        T.check("random vs HashSet reference", true, () -> {
            Random r = new Random(11);
            Trie t = new Trie();
            Set<String> ref = new HashSet<>();
            for (int i = 0; i < 2000; i++) {
                String w = word(r, 1 + r.nextInt(5));
                if (r.nextBoolean()) { t.insert(w); ref.add(w); }
                else {
                    boolean prefix = false;
                    int cnt = 0;
                    for (String x : ref) if (x.startsWith(w)) { prefix = true; cnt++; }
                    if (t.search(w) != ref.contains(w) || t.startsWith(w) != prefix || t.countWordsWithPrefix(w) != cnt) return false;
                }
            }
            return true;
        });
        T.checkWithin("perf: 20k inserts of ~1000-char words", 2000, true, () -> {
            Trie t = new Trie();
            String base = "ab".repeat(500);
            for (int i = 0; i < 20_000; i++) t.insert(base + (char) ('a' + i % 26) + (char) ('a' + (i / 26) % 26) + (char) ('a' + (i / 676) % 26));
            return t.search(base + "aaa") && t.startsWith(base) && !t.search(base) && t.startsWith("ab");
        });
        T.done();
    }

    static boolean tAfterInsert(Trie t) { t.insert("app"); return t.search("app"); }

    static String word(Random r, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append((char) ('a' + r.nextInt(3)));
        return sb.toString();
    }
}

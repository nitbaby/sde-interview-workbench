import java.util.*;

/** Reference solution. Time O(L) per operation, space O(total characters inserted). */
public class Trie {
    private static final class Node {
        final Node[] next = new Node[26];
        boolean end;
        int through; // number of distinct words passing through (or ending at) this node
    }

    private final Node root = new Node();

    public void insert(String word) {
        if (search(word)) return; // keep counts per distinct word
        Node n = root;
        n.through++;
        for (int i = 0; i < word.length(); i++) {
            int c = word.charAt(i) - 'a';
            if (n.next[c] == null) n.next[c] = new Node();
            n = n.next[c];
            n.through++;
        }
        n.end = true;
    }

    public boolean search(String word) {
        Node n = walk(word);
        return n != null && n.end;
    }

    public boolean startsWith(String prefix) {
        return walk(prefix) != null;
    }

    public int countWordsWithPrefix(String prefix) {
        Node n = walk(prefix);
        return n == null ? 0 : n.through;
    }

    private Node walk(String s) {
        Node n = root;
        for (int i = 0; i < s.length() && n != null; i++) n = n.next[s.charAt(i) - 'a'];
        return n;
    }
}

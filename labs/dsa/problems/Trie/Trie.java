import java.util.*;

/*
 * IMPLEMENT TRIE (PREFIX TREE)  (pattern: trie)
 * LeetCode: "Implement Trie (Prefix Tree)"  https://leetcode.com/problems/implement-trie-prefix-tree/
 *
 * Implement a Trie of lowercase words:
 *   void    insert(String word)       add word
 *   boolean search(String word)       true only if exactly this word was inserted
 *   boolean startsWith(String prefix) true if any inserted word starts with prefix
 * Also implement countWordsWithPrefix(prefix): how many inserted words (distinct) start with prefix
 * (a small extension that autocomplete problems need).
 *
 * Constraints: words/prefixes contain only 'a'-'z', length 0..2000; up to 100_000 operations.
 * The empty prefix matches every word; search("") is true only if "" was inserted.
 *
 * Example:
 *   insert("apple"); search("apple") -> true; search("app") -> false;
 *   startsWith("app") -> true; insert("app"); search("app") -> true
 *
 * Hints:
 *   1. Each node has up to 26 children and a flag "a word ends here".
 *   2. insert: walk char by char creating missing children; set the flag on the last node.
 *   3. search = walk then check flag; startsWith = walk only. For the count extension keep a pass-through counter per node
 *      (increment only when the word is new!).
 *
 * Expected: O(L) per operation (L = word length), O(total chars) space.
 */
public class Trie {
    public Trie() {
        // TODO: initialize your node structure
    }

    public void insert(String word) {
        throw new UnsupportedOperationException("TODO");
    }

    public boolean search(String word) {
        throw new UnsupportedOperationException("TODO");
    }

    public boolean startsWith(String prefix) {
        throw new UnsupportedOperationException("TODO");
    }

    public int countWordsWithPrefix(String prefix) {
        throw new UnsupportedOperationException("TODO");
    }
}

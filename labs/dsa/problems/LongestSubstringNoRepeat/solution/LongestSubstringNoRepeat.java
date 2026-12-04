import java.util.*;

/** Reference solution. Time O(n), space O(alphabet): sliding window with last-seen index. */
public class LongestSubstringNoRepeat {
    public int lengthOfLongestSubstring(String s) {
        int[] last = new int[256];
        Arrays.fill(last, -1);
        int best = 0, left = 0;
        for (int right = 0; right < s.length(); right++) {
            int c = s.charAt(right) & 0xFF;
            if (last[c] >= left) left = last[c] + 1;
            last[c] = right;
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
}

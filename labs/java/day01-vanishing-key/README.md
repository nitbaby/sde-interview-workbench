# Day 1: The vanishing HashMap key

**Goal:** see exactly why `equals` without `hashCode` breaks `HashMap`, and why mutable keys are dangerous.

Run: `java VanishingKey.java` (JDK 21). Exit code is non-zero until every check passes.

## Tasks
1. Run it. Explain in one sentence why the first lookup returns `null`.
2. Implement `hashCode()` (TODO 1) with `Objects.hash(x, y)`. Re-run: which lines flip to PASS?
3. Read the "mutated key" output. Why is the entry unreachable while `size()` is still 1?
4. Implement `lookupWithRecordKey()` (TODO 3) with a `record`. What did you no longer have to write, and what can't go wrong?

## What you should observe
- Before the fix: `get(new Point(1,2))` is `null` (identity hashCode puts the copy in another bucket). Surprise: after mutating `p`, `get(p)` still returns "home" because the identity hash never changes, so the "mutated key" check FAILs too. With a value-based `hashCode`, mutation changes the hash and the entry is lost in its old bucket.
- After the fix: that check passes. The mutated key still misses (it sits in the bucket of its old hash) and size stays 1.
- The record check passes once implemented.

Reference: `solution/VanishingKey.java`.

## Say aloud
"What happens if you override `equals` but not `hashCode`, and what is the worst case of `HashMap.get`?"

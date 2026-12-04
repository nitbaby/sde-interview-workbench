# Day 2: Generics and PECS

**Goal:** internalise "Producer Extends, Consumer Super" and bounded types by implementing three small methods.

Run: `java Pecs.java` (JDK 21).

## Tasks
1. `copy(List<? extends T>, List<? super T>)`: why can you copy `List<Integer>` into `List<Number>` and `List<Object>`?
2. `sum(Collection<? extends Number>)`.
3. `max` with `T extends Comparable<? super T>`: why `? super T`? (Think `java.sql.Timestamp extends java.util.Date`.)
4. Uncomment the two compile-error lines at the bottom, read the errors, then re-comment them.

## What you should observe
Starter: most copy/sum/max checks FAIL; the two erasure/array checks already PASS (they demonstrate runtime behaviour). Solution: all 10 PASS.

Reference: `solution/Pecs.java`.

## Say aloud
"What is type erasure and what can't you do because of it? Why are arrays covariant but generics invariant?"

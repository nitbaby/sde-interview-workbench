# Day 3: Sealed types and pattern-matching switch

**Goal:** model a domain as a sealed ADT and let the compiler enforce exhaustiveness.

Run: `java Payments.java` (JDK 21).

## Tasks
1. Implement `fee` with an exhaustive `switch` (no `default`).
2. Add a 4th variant `Crypto` to the `permits` list. Observe the compile error in `describe`; fix `describe` and `fee`, then uncomment the final check.
3. Implement `identifier` using record deconstruction patterns.
4. Why is a `default` branch on a sealed switch an anti-pattern?

## What you should observe
Starter: the 4 `describe` checks PASS; the 6 fee/identifier checks FAIL (exit 1). Solution: 11 checks PASS (includes the crypto check).

Reference: `solution/Payments.java`.

## Say aloud
"How do sealed types make illegal states unrepresentable? How does this compare with the visitor pattern?"

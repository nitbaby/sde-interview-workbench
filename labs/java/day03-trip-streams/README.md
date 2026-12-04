# Day 3: Stream analytics on trips

**Goal:** practise `groupingBy`, `partitioningBy`, `teeing`, `flatMap` and Optional-returning terminal ops.

Run: `java TripLab.java` (JDK 21). Items 1-2 are given; implement the TODOs 3-6.

## Tasks
1. Read the given items 1 and 2 and predict which checks pass before running.
2. Implement `avgPricePerNight` (hint: group by traveller, then `teeing` two summing collectors).
3. Implement `minMaxPrice` in a single pass with `Collectors.teeing`.
4. Implement `mostWidelyTravelled` (distinct cities per traveller; deterministic tie-break).
5. Implement `tags` with `flatMap`.
6. Stretch: rewrite item 1 as a plain loop. Which is more readable? When should you not use streams?

## What you should observe
Starter: items 1-2 PASS, the rest FAIL (exit 1). Solution: all 8 checks PASS.

Reference: `solution/TripLab.java`.

## Say aloud
"Streams are lazy: what triggers execution? When is `parallelStream()` a bad idea?"

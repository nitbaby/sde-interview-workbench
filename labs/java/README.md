# Java labs (Days 1-6)

Self-contained, dependency-free labs. Each lab is one `.java` file you run with the JDK 21 single-file launcher. No Maven, Gradle or JUnit.

## Setup
Install JDK 21 (any vendor), then confirm `java -version` says 21:
- macOS: `brew install --cask temurin@21` (or `brew install openjdk@21`)
- Linux: `sdk install java 21-tem` (SDKMAN) or your package manager's `openjdk-21-jdk`
- Windows: `winget install EclipseAdoptium.Temurin.21.JDK`

If your default `java` is older, set `JAVA_HOME` to the JDK 21 home and put `$JAVA_HOME/bin` first on `PATH`.

## How to run
```bash
cd day01-vanishing-key
java VanishingKey.java            # your starter: FAIL lines + non-zero exit until you finish the TODOs
java solution/VanishingKey.java   # reference: all PASS, exit 0
echo $?                           # 0 = all checks passed
```
Starters print `PASS`/`FAIL` per check and exit non-zero on any failure. Experiment labs run as-is and demonstrate a phenomenon.

## Labs
| Day | Folder / file | You learn | Expected output |
|---|---|---|---|
| 1 | `day01-vanishing-key/VanishingKey.java` | equals/hashCode contract, mutable keys, record fix | starter 3 FAIL; solution 5 PASS |
| 2 | `day02-lru-cache/LRUCache.java` | O(1) LRU with HashMap + doubly linked list | starter 7 FAIL; solution 10 PASS |
| 2 | `day02-pecs-generics/Pecs.java` | PECS, bounded types, erasure, array covariance | starter 7 FAIL; solution 10 PASS |
| 3 | `day03-trip-streams/TripLab.java` | groupingBy, partitioningBy, teeing, flatMap | starter 5 FAIL; solution 8 PASS |
| 3 | `day03-sealed-switch/Payments.java` | sealed types, record patterns, exhaustive switch | starter 6 FAIL; solution 11 PASS |
| 4 | `day04-race/Race.java` | lost updates: plain/volatile vs synchronized/atomic/LongAdder/lock | plain+volatile lose updates; starter 1 FAIL (lock TODO); solution all PASS (~1-3 s) |
| 4 | `day04-deadlock/Deadlock.java [--fix]` | deadlock reproduce/detect (ThreadMXBean), lock ordering | demo detects deadlock, exit 0, no hang; `--fix` starter FAIL, solution PASS |
| 5 | `day05-scatter-gather/ScatterGather.java` | CompletableFuture timeout + fallback + allOf | starter 3 FAIL; solution 5 PASS (~0.5 s) |
| 5 | `day05-virtual-threads/VirtualThreadBench.java` | virtual threads vs fixed pool, 2,000 x 200 ms | pool ~2 s, virtual ~0.2 s, PASS (experiment, no solution) |
| 6 | `day06-memory-leak/Leak.java` | leak signature, bounded cache fix, heap dump workflow | run with `java -Xmx64m Leak.java`: leak grows to ~30 MB, fixed stays flat; starter 3 FAIL |

Each folder has its own `README.md` with tasks, what to observe, and an interview question to answer aloud.
Lessons: `../../content/days/day-01.md` ... `day-06.md`.

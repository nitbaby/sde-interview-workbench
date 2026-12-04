# Day 4: Deadlock demo, detection and fix

**Goal:** provoke a classic lock-ordering deadlock, detect it programmatically, then fix it with lock ordering.

Run:
- `java Deadlock.java` demo mode: reproduces and detects the deadlock, exits 0, does not hang (daemon threads + 2 s join timeout).
- `java Deadlock.java --fix` fix mode: exits 1 until you fix the TODO.

## Tasks
1. Run demo mode. Read which thread is blocked on which lock and who owns it.
2. Make the process hang on purpose (remove `setDaemon` and `System.exit`), run it, then in another terminal run `jps` and `jstack <pid>`. Find "Found one Java-level deadlock".
3. Implement the fix in the `--fix` branch: both threads must acquire locks in the same global order. Re-run with `--fix`.
4. Stretch: solve it with `ReentrantLock.tryLock(timeout)` and back-off instead. What new problem appears (livelock)?

## What you should observe
- Demo: `Deadlock DETECTED among 2 threads`, T1 blocked on a lock owned by T2 and vice versa, then `PASS ... reproduced`.
- `--fix` starter: still detects the deadlock and prints `FAIL`, exit 1. Solution: `PASS  both threads finished, no deadlock`, exit 0.

Reference: `solution/Deadlock.java` (run it with `--fix`).

## Say aloud
"What are the four conditions for deadlock, and which one does lock ordering break? How do you find a deadlock in production?"

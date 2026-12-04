---
{
  "day": 3, "week": 1,
  "title": "Lambdas, Streams, Optional, records & sliding window",
  "summary": "Modern Java idioms interviewers expect from a senior: streams with collectors, Optional done right, records, sealed types.",
  "quiz": "java",
  "labs": [
    {"label": "Stream analytics on trips", "path": "labs/java/day03-trip-streams"},
    {"label": "Sealed types & pattern matching", "path": "labs/java/day03-sealed-switch"},
    {"label": "Longest substring", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "java.util.stream package summary", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/stream/package-summary.html", "kind": "docs"},
    {"label": "JEP 395: Records", "url": "https://openjdk.org/jeps/395", "kind": "docs"},
    {"label": "JEP 441: Pattern Matching for switch", "url": "https://openjdk.org/jeps/441", "kind": "docs"},
    {"label": "Optional Javadoc (API note on intended use)", "url": "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Optional.html", "kind": "docs"}
  ],
  "tasks": [
    { "title": "Functional interfaces, lambdas, method refs, Optional (and its anti-patterns)", "track": "java", "type": "learn", "minutes": 40 },
    { "title": "Lab: stream pipeline on a Trip dataset (groupingBy, partitioningBy, flatMap, teeing)", "track": "java", "type": "hands-on", "minutes": 50 },
    { "title": "Records, sealed interfaces, pattern matching for switch (Java 17-21)", "track": "java", "type": "learn", "minutes": 30 },
    { "title": "Sliding window: Longest Substring Without Repeating, Min Window Substring", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Longest Substring", "url": "https://leetcode.com/problems/longest-substring-without-repeating-characters/" }, { "label": "Minimum Window Substring", "url": "https://leetcode.com/problems/minimum-window-substring/" }] }
  ]
}
---
## Streams: what to know cold
- Streams are **lazy**: nothing runs until a terminal operation.
- Intermediate: `map`, `filter`, `flatMap`, `sorted`, `distinct`, `limit`. Terminal: `collect`, `reduce`, `forEach`, `findFirst`, `anyMatch`.
- A stream can be consumed once.
- `parallelStream()` uses the common ForkJoinPool. Avoid it for I/O or small data; measure first.

## Lab: analyse trips
Paste into a scratch project (JDK 21):
```java
import java.util.*;
import java.util.stream.*;

public class TripLab {
    record Trip(String city, String traveller, int nights, double price) {}

    public static void main(String[] args) {
        var trips = List.of(
            new Trip("Paris", "ana", 4, 820), new Trip("Paris", "raj", 2, 410),
            new Trip("Tokyo", "ana", 7, 1900), new Trip("Lisbon", "li", 3, 390),
            new Trip("Tokyo", "li", 5, 1500));

        // 1. total spend per city, highest first
        trips.stream().collect(Collectors.groupingBy(Trip::city, Collectors.summingDouble(Trip::price)))
             .entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed())
             .forEach(e -> System.out.println(e.getKey() + " " + e.getValue()));

        // 2. long (>=5 nights) vs short trips
        Map<Boolean, List<Trip>> parts = trips.stream().collect(Collectors.partitioningBy(t -> t.nights() >= 5));

        // 3. average price per night, per traveller
        // TODO

        // 4. min and max price in ONE pass using Collectors.teeing
        // TODO

        // 5. the traveller who visited the most distinct cities
        // TODO
    }
}
```
Do the three TODOs. Then rewrite #1 as a plain loop and compare readability. A senior knows when **not** to use streams.

## Optional: rules of thumb
- Use as a **return type** only. Not for fields, parameters, or collections.
- Prefer `map`/`flatMap`/`orElseGet` over `isPresent()` + `get()`.
- `orElse(expensive())` always evaluates its argument; use `orElseGet(() -> expensive())`.

## Records, sealed types, pattern matching
```java
sealed interface Payment permits Card, Wallet, Voucher {}
record Card(String last4) implements Payment {}
record Wallet(String provider) implements Payment {}
record Voucher(String code, int pctOff) implements Payment {}

static String describe(Payment p) {
    return switch (p) {                          // exhaustive: no default needed
        case Card c            -> "card ending " + c.last4();
        case Wallet w          -> "wallet via " + w.provider();
        case Voucher v when v.pctOff() >= 50 -> "big voucher " + v.code();
        case Voucher v         -> "voucher " + v.code();
    };
}
```
Interview angle: model domain states as sealed ADTs so illegal states are unrepresentable and the compiler checks exhaustiveness.

## Sliding window template
```java
int longestUnique(String s) {
    Map<Character, Integer> last = new HashMap<>();
    int best = 0, left = 0;
    for (int right = 0; right < s.length(); right++) {
        Integer prev = last.get(s.charAt(right));
        if (prev != null && prev >= left) left = prev + 1;   // jump past the duplicate
        last.put(s.charAt(right), right);
        best = Math.max(best, right - left + 1);
    }
    return best;
}
```
Ask: *fixed* or *variable* window? What invariant does the window maintain? What do I update when expanding vs shrinking?

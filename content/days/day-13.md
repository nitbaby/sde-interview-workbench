---
{
  "day": 13, "week": 2,
  "title": "Microservice resilience, Kafka messaging & backtracking",
  "summary": "Make TripDesk talk to the world safely: timeouts, retries, circuit breakers, outbox, and event-driven flows.",
  "quiz": "spring",
  "labs": [
    {"label": "TripDesk resilience client, outbox, idempotent consumer", "path": "labs/tripdesk"},
    {"label": "Subsets", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Resilience4j documentation", "url": "https://resilience4j.readme.io/docs/getting-started", "kind": "docs"},
    {"label": "AWS Builders' Library: timeouts, retries and backoff with jitter", "url": "https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter/", "kind": "article"},
    {"label": "Pattern: transactional outbox", "url": "https://microservices.io/patterns/data/transactional-outbox.html", "kind": "article"},
    {"label": "Apache Kafka: core concepts", "url": "https://kafka.apache.org/documentation/#intro_concepts_and_terms", "kind": "docs"}
  ],
  "tasks": [
    { "title": "Resilience patterns: timeout, retry with jitter, circuit breaker, bulkhead, idempotency", "track": "spring", "type": "learn", "minutes": 35 },
    { "title": "Lab: call a flaky 'pricing' service with RestClient + Resilience4j (timeout, retry, circuit breaker, fallback)", "track": "spring", "type": "hands-on", "minutes": 55 },
    { "title": "Kafka fundamentals: topics, partitions, consumer groups, offsets, delivery semantics, outbox pattern", "track": "spring", "type": "learn", "minutes": 35 },
    { "title": "Lab: publish BookingCreated events and consume them idempotently (docker compose Kafka)", "track": "spring", "type": "hands-on", "minutes": 45 },
    { "title": "Backtracking: Subsets, Permutations, Combination Sum, N-Queens", "track": "dsa", "type": "practice", "minutes": 50, "links": [{ "label": "Combination Sum", "url": "https://leetcode.com/problems/combination-sum/" }] }
  ]
}
---
## Resilience: the order of defence
1. **Timeouts** on every remote call (connect + read). No timeout means threads pile up.
2. **Retries** only for idempotent operations, with exponential backoff + jitter and a max budget; retries multiply load during an outage (retry storms).
3. **Circuit breaker**: after a failure threshold, fail fast for a cool-down, then half-open probes.
4. **Bulkhead**: isolate pools so one slow dependency can't starve all threads.
5. **Fallback**: degrade gracefully (cached price, "price unavailable").

## Lab: flaky dependency
```java
@Service
class PricingClient {
    private final RestClient http;
    PricingClient(RestClient.Builder b) {
        var factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofMillis(800));
        this.http = b.baseUrl("http://localhost:9090").requestFactory(factory).build();
    }

    @CircuitBreaker(name = "pricing", fallbackMethod = "cached")
    @Retry(name = "pricing")
    BigDecimal priceFor(String tripId) {
        return http.get().uri("/prices/{id}", tripId).retrieve().body(BigDecimal.class);
    }
    BigDecimal cached(String tripId, Throwable t) { return BigDecimal.valueOf(-1); }   // sentinel: price unavailable
}
```
```yaml
resilience4j:
  circuitbreaker.instances.pricing: { slidingWindowSize: 10, failureRateThreshold: 50, waitDurationInOpenState: 10s }
  retry.instances.pricing: { maxAttempts: 3, waitDuration: 200ms, enableExponentialBackoff: true }
```
Write a tiny stub with `python3 -m http.server`-style endpoint, or use WireMock, that fails 60% of requests. Hammer it with a loop and watch `/actuator/circuitbreakers` flip CLOSED → OPEN → HALF_OPEN. Explain what happens to the retry count when the circuit is open.

## Kafka essentials
- A **topic** is split into **partitions**; ordering is guaranteed **only within a partition**. Same key → same partition.
- A **consumer group** shares partitions; max parallelism = partition count.
- Delivery: producer `acks=all` + `enable.idempotence=true`; consumer commits offsets **after** processing → at-least-once → make handlers **idempotent** (dedupe by event id).
- **Outbox pattern**: write the business row and an `outbox` row in the **same DB transaction**; a relay (poller or CDC/Debezium) publishes. This solves the dual-write problem.
- Poison messages → retry topic + dead-letter topic.

```yaml
# docker-compose.yml (KRaft, single broker)
services:
  kafka:
    image: apache/kafka:3.8.0
    ports: ["9092:9092"]
```
```java
@Component
class BookingEvents {
    private final KafkaTemplate<String, BookingCreated> kafka;
    BookingEvents(KafkaTemplate<String, BookingCreated> kafka) { this.kafka = kafka; }
    void publish(BookingCreated e) { kafka.send("bookings.created", e.tripId(), e); }   // key = tripId keeps per-trip order
}

@KafkaListener(topics = "bookings.created", groupId = "notifications")
void on(BookingCreated e) {
    if (!processed.markIfNew(e.eventId())) return;       // idempotent consumer
    mailer.sendConfirmation(e);
}
```
**Exercise**: kill the consumer mid-processing, restart, and confirm no duplicate emails.

## DSA: backtracking template
```java
List<List<Integer>> subsets(int[] nums) {
    List<List<Integer>> res = new ArrayList<>();
    backtrack(nums, 0, new ArrayList<>(), res);
    return res;
}
void backtrack(int[] nums, int start, List<Integer> path, List<List<Integer>> res) {
    res.add(new ArrayList<>(path));                 // snapshot: every node is an answer
    for (int i = start; i < nums.length; i++) {
        path.add(nums[i]);                          // choose
        backtrack(nums, i + 1, path, res);          // explore
        path.remove(path.size() - 1);               // un-choose
    }
}
```
Choose / explore / un-choose. For duplicates: sort and `if (i > start && nums[i] == nums[i-1]) continue;`. Complexity is usually O(2^n) or O(n!); say so.

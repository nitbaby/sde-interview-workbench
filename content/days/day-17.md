---
{
  "day": 17, "week": 3,
  "title": "Caching, CDN, queues & event streaming; intervals & greedy",
  "summary": "The building blocks of every large design: where to cache, how to invalidate, and how to decouple with queues.",
  "quiz": "system-design",
  "labs": [
    {"label": "Cache stampede and single-flight", "path": "labs/system-design/05-cache-stampede"},
    {"label": "TripDesk cache-aside", "path": "labs/tripdesk"},
    {"label": "Intervals problems", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Scaling Memcache at Facebook (NSDI '13)", "url": "https://www.usenix.org/conference/nsdi13/technical-sessions/presentation/nishtala", "kind": "paper"},
    {"label": "AWS: caching best practices", "url": "https://aws.amazon.com/caching/best-practices/", "kind": "article"},
    {"label": "MDN: HTTP caching", "url": "https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/Caching", "kind": "docs"},
    {"label": "Kafka design", "url": "https://kafka.apache.org/documentation/#design", "kind": "docs"}
  ],
  "tasks": [
    { "title": "Caching: patterns (cache-aside, write-through/back), eviction, invalidation, stampede, hot keys", "track": "system-design", "type": "learn", "minutes": 40 },
    { "title": "Lab: add Redis cache-aside to TripDesk with TTL + jitter; measure p95 before/after", "track": "system-design", "type": "hands-on", "minutes": 55 },
    { "title": "Queues vs logs, delivery semantics, ordering, backpressure, DLQ; CDN basics", "track": "system-design", "type": "learn", "minutes": 30 },
    { "title": "Intervals & greedy: Merge Intervals, Meeting Rooms II, Non-overlapping Intervals, Jump Game", "track": "dsa", "type": "practice", "minutes": 55, "links": [{ "label": "Meeting Rooms II", "url": "https://leetcode.com/problems/meeting-rooms-ii/" }] }
  ]
}
---
## Cache patterns
| Pattern | Flow | Use when |
|---|---|---|
| **Cache-aside** | app reads cache; on miss reads DB and populates | default; read-heavy |
| **Read-through** | cache library loads on miss | simpler app code |
| **Write-through** | write cache + DB synchronously | need fresh cache, accept write latency |
| **Write-behind** | write cache, flush async | very high write rate; risk of loss |

Eviction: LRU, LFU, TTL. **Invalidation** is the hard part: prefer short TTLs + explicit delete on write; version keys (`trip:42:v7`) when needed.

Failure modes (name them!):
- **Stampede / thundering herd**: a hot key expires, thousands hit the DB. Fix: single-flight/lock, early refresh, TTL jitter.
- **Penetration**: queries for non-existent keys bypass cache. Fix: cache negative results, Bloom filter.
- **Hot key**: one key overloads a single Redis shard. Fix: local in-process cache, key replication/suffix.
- **Stale reads** after write: accept, or invalidate on write.

## Lab: Redis cache-aside in Spring
```bash
docker run -d --name redis -p 6379:6379 redis:7-alpine
```
```java
@Service
class TripQueryService {
    private final TripRepository repo;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    TripResponse get(long id) throws JsonProcessingException {
        String key = "trip:" + id;
        String hit = redis.opsForValue().get(key);
        if (hit != null) return json.readValue(hit, TripResponse.class);

        TripResponse fresh = repo.findById(id).map(TripResponse::from).orElseThrow(() -> new TripNotFoundException(id));
        long ttl = 300 + ThreadLocalRandom.current().nextInt(60);          // jitter avoids synchronized expiry
        redis.opsForValue().set(key, json.writeValueAsString(fresh), Duration.ofSeconds(ttl));
        return fresh;
    }
    void evict(long id) { redis.delete("trip:" + id); }                     // call from update/delete
}
```
Or declaratively: `@EnableCaching`, `@Cacheable("trips")`, `@CacheEvict`. Know what it hides.

**Measure**: install `hey` (or `ab`/`wrk`) and compare:
```bash
hey -n 5000 -c 50 http://localhost:8080/api/trips/1
```
Record p50/p95/p99 with and without the cache. Then kill Redis: does TripDesk degrade or fail? (It should degrade: wrap cache calls in try/catch with a circuit breaker.)

## Queues, logs and CDNs
- **Queue (SQS, RabbitMQ)**: each message consumed by one worker, then deleted. Good for task distribution, retries, DLQ.
- **Log (Kafka, Kinesis)**: retained, replayable, multiple independent consumer groups. Good for event sourcing, analytics, fan-out.
- **Backpressure**: bounded queues + consumer scaling on lag; shed load rather than OOM.
- **Exactly-once** is really *at-least-once + idempotent processing* (or transactional writes within one system).
- **CDN**: cache static assets (and cacheable API GETs) at the edge; control with `Cache-Control`, `ETag`, and cache keys; invalidate by versioned URLs.

## DSA: intervals and greedy
```java
int[][] merge(int[][] intervals) {
    Arrays.sort(intervals, (a, b) -> Integer.compare(a[0], b[0]));
    List<int[]> out = new ArrayList<>();
    for (int[] cur : intervals) {
        if (out.isEmpty() || out.get(out.size() - 1)[1] < cur[0]) out.add(cur);
        else out.get(out.size() - 1)[1] = Math.max(out.get(out.size() - 1)[1], cur[1]);
    }
    return out.toArray(new int[0][]);
}

// Meeting Rooms II: min-heap of end times
int minRooms(int[][] iv) {
    Arrays.sort(iv, (a, b) -> a[0] - b[0]);
    PriorityQueue<Integer> ends = new PriorityQueue<>();
    for (int[] m : iv) {
        if (!ends.isEmpty() && ends.peek() <= m[0]) ends.poll();   // reuse a room
        ends.add(m[1]);
    }
    return ends.size();
}
```
For greedy, be ready to **justify** why local choices are globally optimal (exchange argument), not just "it passes tests".

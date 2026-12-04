---
{
  "day": 12, "week": 2,
  "title": "Testing, Actuator & observability; topological sort & union-find",
  "summary": "Prove your service works (unit, slice, integration with Testcontainers) and make it observable (metrics, logs, traces).",
  "quiz": "spring",
  "labs": [
    {"label": "TripDesk tests, Actuator and metrics", "path": "labs/tripdesk"},
    {"label": "Course Schedule, Redundant Connection", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Spring Boot: testing", "url": "https://docs.spring.io/spring-boot/reference/testing/index.html", "kind": "docs"},
    {"label": "Testcontainers guides", "url": "https://testcontainers.com/guides/", "kind": "docs"},
    {"label": "Micrometer documentation", "url": "https://docs.micrometer.io/micrometer/reference/", "kind": "docs"},
    {"label": "Google SRE Book: monitoring distributed systems", "url": "https://sre.google/sre-book/monitoring-distributed-systems/", "kind": "book"}
  ],
  "tasks": [
    { "title": "Testing pyramid in Spring: JUnit 5, Mockito, @WebMvcTest, @DataJpaTest, @SpringBootTest, Testcontainers", "track": "spring", "type": "learn", "minutes": 35 },
    { "title": "Lab: slice tests for controller + repository; Testcontainers Postgres integration test", "track": "spring", "type": "hands-on", "minutes": 60 },
    { "title": "Lab: Actuator health/readiness, Micrometer custom metric, structured logs with trace IDs", "track": "spring", "type": "hands-on", "minutes": 40 },
    { "title": "Topological sort and union-find: Course Schedule, Number of Provinces, Redundant Connection", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Course Schedule", "url": "https://leetcode.com/problems/course-schedule/" }] }
  ]
}
---
## Testing strategy (say this in the interview)
- Many fast **unit** tests (plain JUnit + Mockito, no Spring).
- **Slice** tests: `@WebMvcTest` (controller + MVC infra, mock the service), `@DataJpaTest` (repositories).
- Few **integration** tests with real dependencies via **Testcontainers**, not H2 pretending to be Postgres.
- A thin set of contract/E2E tests. Avoid mocking what you don't own; wrap and mock the wrapper.

## Lab: tests
```java
@WebMvcTest(TripController.class)
class TripControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean TripService service;

    @Test void rejectsInvalidRequest() throws Exception {
        mvc.perform(post("/api/trips").contentType(APPLICATION_JSON)
                .content("{\"destination\":\"\",\"nights\":0,\"travellers\":99}"))
           .andExpect(status().isUnprocessableEntity())
           .andExpect(jsonPath("$.errors.destination").exists());
    }
}

@Testcontainers
@SpringBootTest
class TripRepositoryIT {
    @Container @ServiceConnection
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TripRepository repo;

    @Test void persistsAndFindsByDestination() {
        repo.save(new Trip("Lisbon"));
        assertThat(repo.findByDestination("Lisbon")).hasSize(1);
    }
}
```
`@ServiceConnection` (Boot 3.1+) wires the datasource automatically. (Docker must be running.)

**Mutation check**: temporarily break the validation annotation. Does a test fail? If not, the test is decorative.

## Observability: the three pillars
| Pillar | Spring tool | Question it answers |
|---|---|---|
| Metrics | Micrometer + Prometheus | Is it healthy? Trends? SLOs |
| Logs | Logback JSON + MDC trace/span IDs | What happened in this request? |
| Traces | Micrometer Tracing + OpenTelemetry | Where did the time go across services? |

```yaml
management:
  endpoints.web.exposure.include: health,info,metrics,prometheus
  endpoint.health.probes.enabled: true      # /actuator/health/liveness and /readiness
  metrics.tags.application: tripdesk
```
```java
@Component
class BookingMetrics {
    private final Counter booked;
    BookingMetrics(MeterRegistry reg) { booked = Counter.builder("tripdesk.bookings").tag("channel", "web").register(reg); }
    void bookingCreated() { booked.increment(); }
}
```
Hit `/actuator/prometheus` and find your counter. Define one **SLI/SLO** for the API (e.g. 99% of GET /trips under 300 ms over 30 days) and note the four golden signals: latency, traffic, errors, saturation.

## DSA: graph ordering and connectivity
```java
// Topological sort (Kahn): detect a cycle if not all nodes are processed
boolean canFinish(int n, int[][] prereq) {
    List<List<Integer>> g = new ArrayList<>();
    for (int i = 0; i < n; i++) g.add(new ArrayList<>());
    int[] indeg = new int[n];
    for (int[] p : prereq) { g.get(p[1]).add(p[0]); indeg[p[0]]++; }
    Deque<Integer> q = new ArrayDeque<>();
    for (int i = 0; i < n; i++) if (indeg[i] == 0) q.add(i);
    int seen = 0;
    while (!q.isEmpty()) {
        int u = q.poll(); seen++;
        for (int v : g.get(u)) if (--indeg[v] == 0) q.add(v);
    }
    return seen == n;
}

// Union-Find with path compression + union by size: near O(1)
int[] parent, size;
int find(int x) { return parent[x] == x ? x : (parent[x] = find(parent[x])); }
boolean union(int a, int b) {
    int ra = find(a), rb = find(b);
    if (ra == rb) return false;                // already connected -> this edge makes a cycle
    if (size[ra] < size[rb]) { int t = ra; ra = rb; rb = t; }
    parent[rb] = ra; size[ra] += size[rb];
    return true;
}
```

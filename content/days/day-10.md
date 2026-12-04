---
{
  "day": 10, "week": 2,
  "title": "Spring Data JPA, transactions, N+1 & heaps",
  "summary": "Persistence is where seniors get tested: mappings, fetch strategy, N+1, transaction boundaries, isolation, optimistic locking.",
  "quiz": "spring",
  "labs": [
    {"label": "TripDesk N+1 lab (slow vs fixed endpoints)", "path": "labs/tripdesk"},
    {"label": "Top K Frequent", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Hibernate ORM User Guide", "url": "https://docs.jboss.org/hibernate/orm/6.6/userguide/html_single/Hibernate_User_Guide.html", "kind": "docs"},
    {"label": "Spring Data JPA reference", "url": "https://docs.spring.io/spring-data/jpa/reference/", "kind": "docs"},
    {"label": "Spring Framework: transaction management", "url": "https://docs.spring.io/spring-framework/reference/data-access/transaction.html", "kind": "docs"},
    {"label": "Vlad Mihalcea: the N+1 query problem", "url": "https://vladmihalcea.com/n-plus-1-query-problem/", "kind": "article"}
  ],
  "tasks": [
    { "title": "JPA/Hibernate: entity lifecycle, lazy vs eager, cascade, equals/hashCode on entities", "track": "spring", "type": "learn", "minutes": 40 },
    { "title": "Lab: model Trip -> Booking (1:N), reproduce an N+1, fix with fetch join / @EntityGraph, prove with SQL logs", "track": "spring", "type": "hands-on", "minutes": 60 },
    { "title": "Transactions: propagation, isolation levels, rollback rules, optimistic locking (@Version)", "track": "spring", "type": "learn", "minutes": 30 },
    { "title": "Heaps / PriorityQueue: Kth Largest, Merge K Sorted Lists, Top K Frequent", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Merge k Sorted Lists", "url": "https://leetcode.com/problems/merge-k-sorted-lists/" }] }
  ]
}
---
## Lab: see the N+1 with your own eyes
`application.yml`:
```yaml
spring:
  jpa:
    show-sql: true
    properties:
      hibernate:
        format_sql: true
        generate_statistics: true
logging.level.org.hibernate.stat: DEBUG
```
Entities (trimmed):
```java
@Entity class Trip {
    @Id @GeneratedValue Long id;
    String destination;
    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    List<Booking> bookings = new ArrayList<>();
    @Version Long version;
}
@Entity class Booking {
    @Id @GeneratedValue Long id;
    @ManyToOne(fetch = FetchType.LAZY) Trip trip;
    String traveller;
}
```
Seed 20 trips with 3 bookings each, then:
```java
@Transactional(readOnly = true)
public List<String> travellers() {
    return tripRepo.findAll().stream()                   // 1 query
        .flatMap(t -> t.getBookings().stream())          // +20 queries: the N+1
        .map(Booking::getTraveller).toList();
}
```
Count the statements in the log (or the Hibernate statistics line). Now fix it three ways and compare:
```java
@Query("select distinct t from Trip t join fetch t.bookings")
List<Trip> findAllWithBookings();

@EntityGraph(attributePaths = "bookings")
List<Trip> findByDestination(String d);

// or: spring.jpa.properties.hibernate.default_batch_fetch_size=50
```
Note the gotcha: `join fetch` on a collection **with pagination** makes Hibernate paginate in memory (`HHH90003004`). Use a two-query approach (page ids, then fetch) or batch fetching.

## Transactions: the cheat sheet
- `@Transactional` works through a **proxy**: self-invocation and `private`/`final` methods bypass it.
- Default rollback: unchecked exceptions and `Error` only; use `rollbackFor` for checked.
- Propagation: `REQUIRED` (default), `REQUIRES_NEW` (independent commit, e.g. audit log), `NESTED` (savepoint).
- Isolation: READ_COMMITTED prevents dirty reads; REPEATABLE_READ prevents non-repeatable reads; SERIALIZABLE prevents phantoms. Know the anomaly each prevents.
- **Optimistic locking** (`@Version`) for low-contention updates → `ObjectOptimisticLockingFailureException` → retry or return 409. **Pessimistic** (`@Lock(PESSIMISTIC_WRITE)`, `SELECT ... FOR UPDATE`) for hot rows.
- Keep transactions short; never call remote services inside one.

**Exercise**: write a test that updates the same `Trip` from two threads and prove one gets an optimistic-lock failure.

## DSA: heaps
Use a heap when you need the best/worst repeatedly: top-K, merging sorted streams, scheduling.
```java
// Top K frequent: min-heap of size k keeps the k largest in O(n log k)
int[] topK(int[] nums, int k) {
    Map<Integer, Integer> freq = new HashMap<>();
    for (int n : nums) freq.merge(n, 1, Integer::sum);
    PriorityQueue<Map.Entry<Integer, Integer>> pq = new PriorityQueue<>(Map.Entry.comparingByValue());
    for (var e : freq.entrySet()) {
        pq.offer(e);
        if (pq.size() > k) pq.poll();           // evict smallest frequency
    }
    return pq.stream().mapToInt(Map.Entry::getKey).toArray();
}
```
Compare with bucket sort (O(n)) and mention it. Know that building a heap from n items is O(n), not O(n log n).

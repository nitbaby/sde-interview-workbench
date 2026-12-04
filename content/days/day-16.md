---
{
  "day": 16, "week": 3,
  "title": "Data layer: SQL vs NoSQL, indexing, sharding, replication, CAP; 2-D DP",
  "summary": "Choose the right database and explain how it scales and fails. Index tuning with EXPLAIN.",
  "quiz": "system-design",
  "labs": [
    {"label": "Consistent hashing ring", "path": "labs/system-design/03-consistent-hashing"},
    {"label": "SQL index lab (Postgres)", "path": "labs/system-design/06-sql-index"},
    {"label": "LCS / 2-D DP", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Use The Index, Luke!", "url": "https://use-the-index-luke.com/", "kind": "book"},
    {"label": "PostgreSQL: using EXPLAIN", "url": "https://www.postgresql.org/docs/current/using-explain.html", "kind": "docs"},
    {"label": "Dynamo: Amazon's highly available key-value store", "url": "https://www.allthingsdistributed.com/2007/10/amazons_dynamo.html", "kind": "paper"},
    {"label": "Jepsen: consistency models map", "url": "https://jepsen.io/consistency", "kind": "article"}
  ],
  "tasks": [
    { "title": "SQL vs NoSQL families, ACID vs BASE, CAP/PACELC, consistency models", "track": "system-design", "type": "learn", "minutes": 40 },
    { "title": "Lab: Postgres EXPLAIN ANALYZE; add composite index; see Seq Scan become Index Scan", "track": "system-design", "type": "hands-on", "minutes": 45 },
    { "title": "Replication, sharding strategies, consistent hashing, hot partitions", "track": "system-design", "type": "learn", "minutes": 35 },
    { "title": "DP II (2-D): Unique Paths, Longest Common Subsequence, Edit Distance, 0/1 Knapsack", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Edit Distance", "url": "https://leetcode.com/problems/edit-distance/" }] }
  ]
}
---
## Choosing a datastore
| Need | Pick | Why / watch out |
|---|---|---|
| Transactions, joins, flexible queries | PostgreSQL/MySQL | default choice; scale reads with replicas |
| Huge write throughput, known access pattern, key lookups | DynamoDB / Cassandra | design the table around queries; no ad-hoc joins |
| Document with nested data | MongoDB | schema flexibility vs cross-document txns |
| Caching, counters, leaderboards, rate limits | Redis | memory-bound; persistence is optional |
| Full-text / faceted search | Elasticsearch/OpenSearch | not a source of truth |
| Time series | TimescaleDB / Prometheus / InfluxDB | |
| Graph relationships | Neo4j | |
| Large files | S3 object store | metadata in DB, blob in S3 |

## CAP and PACELC, honestly
During a **P**artition choose **C**onsistency or **A**vailability. **E**lse (normal operation) you still trade **L**atency vs **C**onsistency. Real answer: "It's per-operation: payments need strong consistency, a view counter doesn't."

Consistency ladder: linearizable > sequential > causal > read-your-writes > eventual.

## Lab: indexes make or break queries
```bash
docker run -d --name pg -e POSTGRES_PASSWORD=pw -p 5432:5432 postgres:16-alpine
docker exec -it pg psql -U postgres
```
```sql
CREATE TABLE bookings (id bigserial PRIMARY KEY, trip_id int, traveller_id int, status text, created_at timestamptz);
INSERT INTO bookings (trip_id, traveller_id, status, created_at)
SELECT (random()*100000)::int, (random()*50000)::int,
       (ARRAY['NEW','PAID','CANCELLED'])[1+(random()*2)::int],
       now() - (random()*365 || ' days')::interval
FROM generate_series(1, 2000000);
ANALYZE bookings;

EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM bookings WHERE traveller_id = 4242 AND status = 'PAID' ORDER BY created_at DESC LIMIT 10;
-- note: Seq Scan, runtime in ms

CREATE INDEX idx_bookings_traveller_status_created ON bookings (traveller_id, status, created_at DESC);
-- rerun EXPLAIN: Index Scan, and the sort disappears
```
Write down: (1) why column **order** in a composite index matters (equality first, then range/sort); (2) what a **covering index** is; (3) why indexes slow writes; (4) why low-cardinality columns (status alone) are poor index candidates; (5) when the planner ignores an index.

## Replication and sharding
- **Leader/follower**: writes to leader, async replicas serve reads → **replication lag** → read-your-writes issue (route a user's reads to the leader briefly, or use a session token).
- **Sharding** splits data by key: **range** (hot spots, easy scans), **hash** (even, no range scans), **directory** (flexible, extra hop). Pick the shard key from the dominant access pattern; avoid keys that create hotspots (e.g. celebrity user, timestamp).
- **Consistent hashing** with virtual nodes moves only ~1/N of keys when nodes change.
- Cross-shard queries/transactions are expensive: use sagas and denormalisation.
- **Resharding** plan: start with more logical shards than physical nodes.

## DSA: 2-D DP
```java
int lcs(String a, String b) {
    int[][] dp = new int[a.length() + 1][b.length() + 1];   // dp[i][j] = LCS of a[0..i), b[0..j)
    for (int i = 1; i <= a.length(); i++)
        for (int j = 1; j <= b.length(); j++)
            dp[i][j] = a.charAt(i - 1) == b.charAt(j - 1)
                ? dp[i - 1][j - 1] + 1
                : Math.max(dp[i - 1][j], dp[i][j - 1]);
    return dp[a.length()][b.length()];
}
```
Row `i` only needs row `i-1`, so space reduces to O(min(m, n)). Say it.

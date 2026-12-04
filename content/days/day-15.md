---
{
  "day": 15, "week": 3,
  "title": "System design framework, estimation & scaling basics; 1-D DP",
  "summary": "Learn a repeatable 45-minute structure, practise back-of-envelope math, and cover load balancing and stateless scaling.",
  "quiz": "system-design",
  "labs": [
    {"label": "Estimation drill", "path": "labs/system-design/01-estimation"},
    {"label": "Coin Change", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "System Design Primer", "url": "https://github.com/donnemartin/system-design-primer", "kind": "article"},
    {"label": "Designing Data-Intensive Applications", "url": "https://dataintensive.net/", "kind": "book"},
    {"label": "Latency numbers every programmer should know (interactive)", "url": "https://colin-scott.github.io/personal_website/research/interactive_latency.html", "kind": "article"},
    {"label": "Hello Interview: system design in a hurry", "url": "https://www.hellointerview.com/learn/system-design/in-a-hurry/introduction", "kind": "course"}
  ],
  "tasks": [
    { "title": "The framework: requirements, estimation, API, data model, high-level design, deep dives, trade-offs", "track": "system-design", "type": "learn", "minutes": 40 },
    { "title": "Back-of-envelope: memorise the latency/size numbers; do 5 estimation drills", "track": "system-design", "type": "hands-on", "minutes": 35 },
    { "title": "Scaling basics: vertical vs horizontal, stateless services, L4 vs L7 load balancing, health checks", "track": "system-design", "type": "learn", "minutes": 30 },
    { "title": "DP I (1-D): Climbing Stairs, House Robber, Coin Change, LIS", "track": "dsa", "type": "practice", "minutes": 60, "links": [{ "label": "Coin Change", "url": "https://leetcode.com/problems/coin-change/" }, { "label": "House Robber", "url": "https://leetcode.com/problems/house-robber/" }] }
  ]
}
---
## The 45-minute structure
| Minutes | Step | You produce |
|---|---|---|
| 0-5 | **Requirements**: functional, non-functional (scale, latency, availability, consistency), out of scope | a short bullet list agreed with the interviewer |
| 5-10 | **Estimation**: QPS, storage, bandwidth | 3-4 numbers that drive decisions |
| 10-15 | **API + data model** | endpoints, key entities, access patterns |
| 15-30 | **High-level design** | boxes and arrows, one request traced end-to-end |
| 30-42 | **Deep dives** (2 hot spots) | bottleneck, data partitioning, caching, failure handling |
| 42-45 | **Trade-offs & wrap-up** | what you'd monitor, what you'd do next |

**Senior signal**: you *drive* the conversation, name trade-offs unprompted ("I'm choosing eventual consistency here because...") and quantify.

## Numbers every engineer should know
| Operation | Rough time |
|---|---|
| L1 cache / main memory ref | 1 ns / 100 ns |
| SSD random read | ~100 µs |
| Same-datacenter round trip | ~0.5 ms |
| HDD seek / cross-continent RTT | ~10 ms / ~150 ms |

Powers of two: 1 KB = 10³, 1 MB = 10⁶, 1 GB = 10⁹, 1 TB = 10¹² bytes. 1 day ≈ 10⁵ seconds (86,400). 1M requests/day ≈ 12 QPS.

### Estimation drill (do it on paper)
*A URL shortener gets 100M new URLs/month with a 10:1 read:write ratio. Keep for 5 years.*
- Writes: 100M / (30 × 86,400) ≈ **40/s**; reads ≈ **400/s**; peak ×3 ≈ 1.2k/s. Easy for one DB, so scale is about **availability**, not throughput.
- Storage: 100M × 12 × 5 yrs = 6B records × ~500 B ≈ **3 TB**. Fits a sharded or modest cluster.
- Key space: base62 with 7 chars = 62⁷ ≈ 3.5 T keys, enough.

Now do three more: (a) chat messages for 50M DAU, (b) photo uploads for 10M users, (c) your own TripDesk at 5M bookings/day. For each: QPS, peak QPS, storage/yr, bandwidth.

## Scaling building blocks
- **Stateless app tier** behind a load balancer; keep sessions in Redis/JWT, not memory.
- **L4** (TCP, fast, dumb) vs **L7** (HTTP routing, TLS termination, path-based rules, retries).
- Algorithms: round robin, least connections, consistent hashing (for caches/sticky routing).
- **Health checks** (liveness vs readiness) and **graceful draining** during deploys.
- Scale reads with replicas and caches before you shard writes.

## DSA: 1-D DP in four steps
1. Define `dp[i]` in words (what does it mean?).
2. Recurrence from smaller subproblems.
3. Base cases.
4. Order of computation, then space-optimise.
```java
int coinChange(int[] coins, int amount) {
    int[] dp = new int[amount + 1];
    Arrays.fill(dp, amount + 1);          // "infinity"
    dp[0] = 0;
    for (int a = 1; a <= amount; a++)
        for (int c : coins)
            if (c <= a) dp[a] = Math.min(dp[a], dp[a - c] + 1);
    return dp[amount] > amount ? -1 : dp[amount];
}
```
Top-down memoization is the same recurrence with a cache; mention both and why you pick one.

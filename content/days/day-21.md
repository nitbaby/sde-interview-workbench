---
{
  "day": 21,
  "week": 3,
  "title": "Week 3 review & full system design mock",
  "summary": "Two timed designs with self-critique, quiz sweep, and a TripDesk docker tag.",
  "quiz": "system-design",
  "deeper": [
    {"label": "Pat Helland: Life beyond distributed transactions", "url": "https://queue.acm.org/detail.cfm?id=3025012", "kind": "paper"},
    {"label": "AWS Builders' Library", "url": "https://aws.amazon.com/builders-library/", "kind": "article"},
    {"label": "Hello Interview: system design breakdowns", "url": "https://www.hellointerview.com/learn/system-design/in-a-hurry/introduction", "kind": "course"},
    {"label": "Google SRE Book: table of contents", "url": "https://sre.google/sre-book/table-of-contents/", "kind": "book"}
  ],
  "tasks": [
    { "title": "Take the System Design and Docker/K8s quizzes; flashcard every miss", "track": "system-design", "type": "review", "minutes": 30 },
    { "title": "Full mock #1: Design a hotel booking system (double-booking, search, payments) in 45 min", "track": "system-design", "type": "mock", "minutes": 60 },
    { "title": "Full mock #2: Design a distributed job scheduler or an API gateway in 45 min", "track": "system-design", "type": "mock", "minutes": 60 },
    { "title": "Tag TripDesk v0.2 with Dockerfile + compose; push to your repo", "track": "devops", "type": "hands-on", "minutes": 20 }
  ]
}
---
## Mock #1: hotel booking (travel domain: very relevant!)
Use the day 15 framework. **Must-hit points**
- **Inventory model**: `room_type × date` availability rows; search reads from a denormalised/cached index (Elasticsearch/read replica), booking writes hit the source of truth.
- **Preventing double booking**: decrement availability atomically (`UPDATE ... SET available = available - 1 WHERE room_type_id=? AND date=? AND available > 0`), or pessimistic lock, or optimistic version. Discuss **hold with TTL** during checkout (reserve then confirm).
- **Payment flow**: saga with compensation (hold → charge → confirm; on failure release). **Idempotency keys** on charge. Outbox for events.
- **Search**: heavy read; cache by (destination, dates, filters) with short TTL; eventual consistency between search and inventory is OK, but the final booking step re-validates.
- **Overbooking** is sometimes a deliberate business choice; mention it.
- Multi-region, partner/supplier APIs that are slow/flaky (timeouts, bulkheads, async aggregation).

## Mock #2: pick one
**Job scheduler**: API to schedule one-off/cron jobs, workers execute at least once; components: scheduler (time-partitioned store, e.g. DB table indexed by `run_at` or a delay queue), leader election/partitioned pollers, lease-based job claiming (`visibility timeout`), retries/backoff/DLQ, idempotent jobs, observability.
**API gateway**: auth, rate limiting, routing, request/response transform, circuit breaking, observability, config hot-reload, canary routing; control plane vs data plane.

## Self-review rubric (score yourself honestly)
| Dimension | Weak | Strong |
|---|---|---|
| Requirements | jumped to boxes | clarified scale, consistency, scope |
| Estimation | skipped | numbers drove a decision |
| Data model/API | vague | access patterns → schema/keys |
| Deep dive | breadth only | one bottleneck explored to the bottom |
| Failure handling | "it's replicated" | specific failure → specific mitigation |
| Trade-offs | single solution | alternatives with reasons |
| Communication | monologue | checked in, adjusted |

Record your voice for the first 10 minutes and listen back. Cut filler, and make sure you state your assumptions.

## Week 3 retrospective
- Which building block (cache, queue, shard, replica) do you still reach for too quickly?
- Which case study would you pick as your "go-to" example from your real experience? Prepare 3 minutes on it.

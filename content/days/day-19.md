---
{
  "day": 19, "week": 3,
  "title": "Case studies II: news feed, chat, notifications",
  "summary": "Fan-out, real-time delivery, and reliable notification pipelines: the patterns behind most senior-level prompts.",
  "quiz": "system-design",
  "deeper": [
    {"label": "System Design Primer: design the Twitter timeline", "url": "https://github.com/donnemartin/system-design-primer/blob/master/solutions/system_design/twitter/README.md", "kind": "article"},
    {"label": "How Discord stores trillions of messages", "url": "https://discord.com/blog/how-discord-stores-trillions-of-messages", "kind": "article"},
    {"label": "Pattern: Saga", "url": "https://microservices.io/patterns/data/saga.html", "kind": "article"},
    {"label": "ByteByteGo system design resources", "url": "https://bytebytego.com/", "kind": "course"}
  ],
  "tasks": [
    { "title": "News feed: fan-out on write vs read, hybrid for celebrities, ranking", "track": "system-design", "type": "learn", "minutes": 40 },
    { "title": "Chat: WebSockets, presence, message ordering, delivery receipts, storage", "track": "system-design", "type": "learn", "minutes": 35 },
    { "title": "Practice: design a notification service (email/push/SMS) in 40 min, then compare", "track": "system-design", "type": "mock", "minutes": 45 },
    { "title": "Mixed DSA: 2 mediums from topics you rated weakest", "track": "dsa", "type": "practice", "minutes": 60 }
  ]
}
---
## Case: news feed
**Core question**: when Alice posts, how do her 500 followers see it quickly?
- **Fan-out on write (push)**: write the post id into each follower's feed list (Redis list / wide-row). Reads are O(1) and fast; writes cost O(followers).
- **Fan-out on read (pull)**: at read time, merge recent posts from followed accounts. Cheap writes; slow reads.
- **Hybrid**: push for normal users; **pull for celebrities** (millions of followers) and merge at read. This is the expected senior answer.

Components: post service, social graph store, feed service, cache of per-user feed ids (hydrate post bodies from a post cache), ranking service (chronological → ML), media in S3+CDN, async fan-out workers on Kafka. Discuss: pagination by cursor, deletion propagation, cold start, hot-key celebrity.

## Case: chat system
- **Transport**: WebSocket (bi-directional) with HTTP fallback; stateless chat servers behind an L4/L7 LB with connection registry (`userId → serverId` in Redis) so a message to user B is routed to the server holding B's socket.
- **Message flow**: sender → chat server → persist (Kafka/DB) → look up recipient's server → push; offline users → push notification + store for sync.
- **Ordering**: per-conversation sequence number (monotonic per chat); IDs from a sequencer or Snowflake; clients dedupe by message id.
- **Delivery receipts**: sent → delivered → read, as small events.
- **Storage**: write-heavy append, query by `(conversationId, seq)` → Cassandra/Dynamo with partition key = conversation; hot groups need bucketing.
- **Presence**: heartbeat with TTL in Redis; don't broadcast to all friends, only subscribers.
- **Scale**: 50M concurrent sockets ÷ ~100k per server ≈ 500+ servers. Say it.

## Practice case: notification service
Requirements to extract: channels (email, push, SMS), priority (OTP vs marketing), user preferences/quiet hours, templates/localisation, rate limits per user, exactly-once-ish (no duplicate OTP), delivery tracking, scale: 100M/day with 10× spikes.

Reference skeleton:
1. API / event ingestion → validate → **idempotency key** → write to `notifications` table (status `PENDING`) + outbox.
2. Kafka topics per priority (`otp`, `transactional`, `marketing`) so a marketing blast can't delay OTPs.
3. Channel workers: template render → preference check → rate limiter → provider call (SES/FCM/Twilio) with retries + backoff → DLQ.
4. Provider webhooks update delivery status; metrics + alerts on failure rate/latency per provider.
5. Failover between providers via circuit breaker.

## Interview habits to practise today
- State assumptions: "I'll assume read-heavy 100:1, tell me if wrong."
- Trace **one request** through your diagram out loud.
- Name **two alternatives** and why you rejected them.
- Proactively raise failure modes: "what if Redis is down? a region fails? a consumer lags?"

## Self-grade your notification design (0-2 each)
Requirements clear · estimation · API · data model · bottleneck found · failure handling · trade-offs named · monitoring. Below 10/16? Re-do it tomorrow from scratch.

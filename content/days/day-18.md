---
{
  "day": 18, "week": 3,
  "title": "Case studies I: URL shortener & rate limiter; tries",
  "summary": "Two classic designs end-to-end, then implement a rate limiter for real.",
  "quiz": "system-design",
  "labs": [
    {"label": "Rate limiters (token bucket, sliding window)", "path": "labs/system-design/02-rate-limiter"},
    {"label": "Short-ID generation", "path": "labs/system-design/04-id-generation"},
    {"label": "TripDesk rate-limit filter", "path": "labs/tripdesk"},
    {"label": "Trie", "path": "labs/dsa"}
  ],
  "deeper": [
    {"label": "Stripe: scaling your API with rate limiters", "url": "https://stripe.com/blog/rate-limiters", "kind": "article"},
    {"label": "Redis: rate limiting", "url": "https://redis.io/glossary/rate-limiting/", "kind": "docs"},
    {"label": "System Design Primer: Pastebin / URL shortener", "url": "https://github.com/donnemartin/system-design-primer/blob/master/solutions/system_design/pastebin/README.md", "kind": "article"},
    {"label": "Trie (Wikipedia)", "url": "https://en.wikipedia.org/wiki/Trie", "kind": "article"}
  ],
  "tasks": [
    { "title": "Design walkthrough: URL shortener (ID generation, redirects, analytics, abuse)", "track": "system-design", "type": "learn", "minutes": 40 },
    { "title": "Practice: design a rate limiter on paper in 35 min; compare with the reference below", "track": "system-design", "type": "mock", "minutes": 40 },
    { "title": "Lab: implement token-bucket rate limiting in Redis (Lua) + a Spring filter", "track": "system-design", "type": "hands-on", "minutes": 50 },
    { "title": "Tries: Implement Trie, Word Search II, Design Autocomplete", "track": "dsa", "type": "practice", "minutes": 50, "links": [{ "label": "Implement Trie", "url": "https://leetcode.com/problems/implement-trie-prefix-tree/" }] }
  ]
}
---
## Design 1: URL shortener (reference)
**Requirements**: create short link, redirect, optional custom alias/expiry, analytics. 99.99% redirect availability, p99 < 50 ms. Reads ≫ writes (100:1). *(Numbers from day 15.)*

**API**: `POST /v1/links {url, alias?, ttl?}` → `201 {short}`; `GET /{code}` → `302 Location`.
*Why 302 not 301?* 301 is cached by browsers, so you lose analytics and can't change/expire the target.

**Key generation** (the interesting part):
| Approach | Pros | Cons |
|---|---|---|
| Hash(url) → first 7 chars | stateless | collisions, need check-and-retry |
| Global counter → base62 | no collisions | counter is a bottleneck/predictable |
| **Range allocation**: each app node leases a block (e.g. 1M ids) from a coordinator | scalable, no per-write coordination | gaps; add shuffle/Feistel to avoid guessable ids |
| Snowflake-style ID | decentralised, sortable | 64-bit → longer string |

**Storage**: key-value access pattern (`code → url`) → DynamoDB/Cassandra, or Postgres sharded by `code`. **Cache** hot codes in Redis/CDN (redirects are cacheable). **Analytics** via async events to Kafka, never in the redirect path.

**Deep dives**: abuse/malware scanning, expiry cleanup job, multi-region (replicate reads; single-writer or conflict-free ids), custom alias uniqueness (unique constraint → 409).

## Design 2: Rate limiter (do it yourself first!)
Set a 35-minute timer. Cover: where it lives (gateway/sidecar/app), identity (user/IP/API key), algorithm, distributed state, failure mode, response (`429` + `Retry-After`), config/rules.

**Reference answer**
| Algorithm | Behaviour | Note |
|---|---|---|
| Fixed window | simple counter per window | 2× burst at boundary |
| Sliding log | exact | O(n) memory |
| Sliding window counter | weighted prev+cur window | good accuracy, cheap |
| **Token bucket** | refill rate r, capacity b; allows bursts | most common |
| Leaky bucket | smooths output | queue-like |

Distributed: central Redis with an **atomic** Lua script (no read-modify-write race). Decide fail-open (availability) vs fail-closed (protect backend) for when Redis is down: usually fail-open with local fallback limits.

## Lab: token bucket in Redis
```lua
-- KEYS[1]=bucket key; ARGV: capacity, refill_per_sec, now_ms, cost
local cap, rate, now, cost = tonumber(ARGV[1]), tonumber(ARGV[2]), tonumber(ARGV[3]), tonumber(ARGV[4])
local b = redis.call('HMGET', KEYS[1], 'tokens', 'ts')
local tokens, ts = tonumber(b[1]) or cap, tonumber(b[2]) or now
tokens = math.min(cap, tokens + (now - ts) / 1000 * rate)
local allowed = tokens >= cost
if allowed then tokens = tokens - cost end
redis.call('HSET', KEYS[1], 'tokens', tokens, 'ts', now)
redis.call('PEXPIRE', KEYS[1], math.ceil(cap / rate * 1000) * 2)
return allowed and 1 or 0
```
```java
@Component
class RateLimitFilter extends OncePerRequestFilter {
    private final StringRedisTemplate redis;
    private final RedisScript<Long> script = RedisScript.of(new ClassPathResource("tokenbucket.lua"), Long.class);

    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String id = Optional.ofNullable(req.getHeader("X-Api-Key")).orElse(req.getRemoteAddr());
        Long ok = redis.execute(script, List.of("rl:" + id), "10", "5", String.valueOf(System.currentTimeMillis()), "1");
        if (ok != null && ok == 0) {
            res.setStatus(429); res.setHeader("Retry-After", "1"); return;
        }
        chain.doFilter(req, res);
    }
}
```
Fire 30 requests in a loop and confirm ~10 pass immediately then ~5/s. Write a unit test with an injectable clock.

## DSA: tries
```java
class Trie {
    private final Trie[] next = new Trie[26];
    private boolean end;
    void insert(String w) { Trie t = this; for (char c : w.toCharArray()) { if (t.next[c-'a'] == null) t.next[c-'a'] = new Trie(); t = t.next[c-'a']; } t.end = true; }
    boolean search(String w) { Trie t = walk(w); return t != null && t.end; }
    boolean startsWith(String p) { return walk(p) != null; }
    private Trie walk(String s) { Trie t = this; for (char c : s.toCharArray()) { t = t.next[c-'a']; if (t == null) return null; } return t; }
}
```
Use a trie when you have many prefix queries; mention memory cost and `HashMap` children for large alphabets.

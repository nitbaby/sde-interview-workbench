package dev.tripdesk.ratelimit;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token bucket: capacity b (burst) refilled at r tokens/second. A request costs 1 token.
 * Time comes from an injectable Clock so tests can move it without sleeping.
 * Single-node only; production state lives in Redis (RedisTokenBucketLimiter) so all replicas share it.
 * Known gap: idle buckets are never evicted (add a Caffeine cache with expireAfterAccess to fix).
 */
public class InMemoryTokenBucketLimiter implements RateLimiter {
    private static final class Bucket {
        double tokens;
        long lastMillis;
        Bucket(double tokens, long lastMillis) { this.tokens = tokens; this.lastMillis = lastMillis; }
    }

    private final Clock clock;
    private final int capacity;
    private final double refillPerSecond;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public InMemoryTokenBucketLimiter(Clock clock, int capacity, double refillPerSecond) {
        this.clock = clock;
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
    }

    @Override
    public Decision tryAcquire(String key) {
        long now = clock.millis();
        Bucket b = buckets.computeIfAbsent(key, k -> new Bucket(capacity, now));
        synchronized (b) { // per-key lock: the read-modify-write must be atomic
            double elapsedSec = Math.max(0, now - b.lastMillis) / 1000.0;
            b.tokens = Math.min(capacity, b.tokens + elapsedSec * refillPerSecond);
            b.lastMillis = now;
            if (b.tokens >= 1) {
                b.tokens -= 1;
                return new Decision(true, 0);
            }
            long wait = (long) Math.ceil((1 - b.tokens) / refillPerSecond);
            return new Decision(false, Math.max(1, wait));
        }
    }
}

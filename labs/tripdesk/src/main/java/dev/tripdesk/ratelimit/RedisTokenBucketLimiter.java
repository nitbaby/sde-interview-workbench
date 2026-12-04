package dev.tripdesk.ratelimit;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** Distributed token bucket: the whole read-refill-decide-write runs atomically inside Redis (tokenbucket.lua). */
public class RedisTokenBucketLimiter implements RateLimiter {
    private static final Logger log = LoggerFactory.getLogger(RedisTokenBucketLimiter.class);
    private static final RedisScript<Long> SCRIPT = RedisScript.of(new ClassPathResource("tokenbucket.lua"), Long.class);

    private final StringRedisTemplate redis;
    private final Clock clock;
    private final int capacity;
    private final double refillPerSecond;

    public RedisTokenBucketLimiter(StringRedisTemplate redis, Clock clock, int capacity, double refillPerSecond) {
        this.redis = redis;
        this.clock = clock;
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
    }

    @Override
    public Decision tryAcquire(String key) {
        try {
            Long ok = redis.execute(SCRIPT, List.of("rl:" + key), String.valueOf(capacity), String.valueOf(refillPerSecond),
                    String.valueOf(clock.millis()), "1");
            if (ok != null && ok == 0) return new Decision(false, Math.max(1, (long) Math.ceil(1 / refillPerSecond)));
            return new Decision(true, 0);
        } catch (RuntimeException e) {
            log.warn("Redis rate limiter unavailable, failing OPEN: {}", e.toString()); // availability over protection (a choice!)
            return new Decision(true, 0);
        }
    }
}

package dev.tripdesk.ratelimit;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
@ConditionalOnProperty(name = "tripdesk.rate-limit.enabled", havingValue = "true", matchIfMissing = true)
public class RateLimitConfig {

    @Bean
    @ConditionalOnMissingBean
    Clock clock() { return Clock.systemUTC(); }

    @Bean
    @Profile("!redis")
    RateLimiter inMemoryLimiter(Clock clock, @Value("${tripdesk.rate-limit.capacity:10}") int capacity,
                                @Value("${tripdesk.rate-limit.refill-per-second:5}") double refill) {
        return new InMemoryTokenBucketLimiter(clock, capacity, refill);
    }

    @Bean
    @Profile("redis")
    RateLimiter redisLimiter(StringRedisTemplate redis, Clock clock, @Value("${tripdesk.rate-limit.capacity:10}") int capacity,
                             @Value("${tripdesk.rate-limit.refill-per-second:5}") double refill) {
        return new RedisTokenBucketLimiter(redis, clock, capacity, refill);
    }

    @Bean
    RateLimitFilter rateLimitFilter(RateLimiter limiter) { return new RateLimitFilter(limiter); }
}

package dev.tripdesk.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * Day 17 cache-aside through Spring Cache.
 *
 * TTL jitter: if every entry lives exactly 300 s, entries written in the same burst expire together and the
 * database sees a thundering herd. Adding a random 0-20 % to each TTL spreads the expiries out.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    static final long BASE_TTL_SECONDS = 300;

    static Duration jitteredTtl() {
        return Duration.ofSeconds(BASE_TTL_SECONDS + ThreadLocalRandom.current().nextLong(BASE_TTL_SECONDS / 5 + 1));
    }

    @Bean
    @Profile("!redis")
    CacheManager caffeineCacheManager() {
        CaffeineCacheManager mgr = new CaffeineCacheManager();
        mgr.setCaffeine(Caffeine.newBuilder().maximumSize(10_000).expireAfter(new Expiry<Object, Object>() {
            public long expireAfterCreate(Object k, Object v, long now) { return jitteredTtl().toNanos(); }
            public long expireAfterUpdate(Object k, Object v, long now, long cur) { return jitteredTtl().toNanos(); }
            public long expireAfterRead(Object k, Object v, long now, long cur) { return cur; }
        }));
        return mgr;
    }

    /** Profile `redis`: shared across replicas. Values use the JDK serializer (TripResponse is Serializable). */
    @Bean
    @Profile("redis")
    CacheManager redisCacheManager(RedisConnectionFactory cf) {
        RedisCacheConfiguration cfg = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith("tripdesk:")
                .entryTtl((key, value) -> jitteredTtl());
        return RedisCacheManager.builder(cf).cacheDefaults(cfg).build();
    }

    /** A cache outage must degrade to "slower" (hit the DB), never to "errors". */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            public void handleCacheGetError(RuntimeException e, Cache c, Object k) { log.warn("cache GET failed ({}): {}", c.getName(), e.toString()); }
            public void handleCachePutError(RuntimeException e, Cache c, Object k, Object v) { log.warn("cache PUT failed ({}): {}", c.getName(), e.toString()); }
            public void handleCacheEvictError(RuntimeException e, Cache c, Object k) { log.warn("cache EVICT failed ({}): {}", c.getName(), e.toString()); }
            public void handleCacheClearError(RuntimeException e, Cache c) { log.warn("cache CLEAR failed ({}): {}", c.getName(), e.toString()); }
        };
    }
}

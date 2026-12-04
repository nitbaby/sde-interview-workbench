package dev.tripdesk.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** No sleeping: the Clock is injected and advanced by hand. */
class InMemoryTokenBucketLimiterTest {
    static class MutableClock extends Clock {
        Instant now = Instant.parse("2030-01-01T00:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    final MutableClock clock = new MutableClock();
    final InMemoryTokenBucketLimiter limiter = new InMemoryTokenBucketLimiter(clock, 10, 5); // burst 10, 5/s

    @Test
    void allowsBurstThenRejects() {
        for (int i = 0; i < 10; i++) assertThat(limiter.tryAcquire("a").allowed()).as("request %d", i).isTrue();
        RateLimiter.Decision d = limiter.tryAcquire("a");
        assertThat(d.allowed()).isFalse();
        assertThat(d.retryAfterSeconds()).isEqualTo(1);
    }

    @Test
    void refillsAtConfiguredRate() {
        for (int i = 0; i < 10; i++) limiter.tryAcquire("a");
        clock.advance(Duration.ofMillis(200));                    // 0.2 s * 5/s = 1 token
        assertThat(limiter.tryAcquire("a").allowed()).isTrue();
        assertThat(limiter.tryAcquire("a").allowed()).isFalse();
    }

    @Test
    void neverExceedsCapacityAfterLongIdle() {
        clock.advance(Duration.ofHours(1));
        int allowed = 0;
        for (int i = 0; i < 30; i++) if (limiter.tryAcquire("a").allowed()) allowed++;
        assertThat(allowed).isEqualTo(10);
    }

    @Test
    void keysAreIndependent() {
        for (int i = 0; i < 10; i++) limiter.tryAcquire("a");
        assertThat(limiter.tryAcquire("a").allowed()).isFalse();
        assertThat(limiter.tryAcquire("b").allowed()).isTrue();
    }
}

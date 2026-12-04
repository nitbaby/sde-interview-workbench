package dev.tripdesk.ratelimit;

public interface RateLimiter {
    record Decision(boolean allowed, long retryAfterSeconds) {}

    Decision tryAcquire(String key);
}

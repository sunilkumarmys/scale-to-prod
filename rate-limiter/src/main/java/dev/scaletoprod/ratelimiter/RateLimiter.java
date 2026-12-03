package dev.scaletoprod.ratelimiter;

/**
 * Decides whether one more request for a key (an IP, a user, an API key) is allowed right now.
 *
 * <p>Every algorithm in this series implements this one interface, so the web layer never
 * changes when we swap fixed window for sliding window, token bucket or a Redis-backed version.
 */
public interface RateLimiter {

    RateLimitResult tryAcquire(String key);
}

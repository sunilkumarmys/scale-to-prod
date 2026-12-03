package dev.scaletoprod.ratelimiter.algorithms;

import dev.scaletoprod.ratelimiter.RateLimitResult;
import dev.scaletoprod.ratelimiter.RateLimiter;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Episode 1: fixed window counter, in memory.
 *
 * <p>Time is cut into windows of equal length (for example, every minute starting at :00).
 * Each key gets a counter per window; once the counter passes the limit, requests are
 * rejected until the next window starts.
 *
 * <p>Known limitations, fixed later in the series:
 * <ul>
 *   <li>Boundary burst: a client can send {@code limit} requests at the end of one window and
 *       {@code limit} more at the start of the next, so 2x the limit gets through in a short
 *       time (Episode 2: sliding window).</li>
 *   <li>Single instance only: each app instance has its own map, so two instances allow
 *       2x the limit (Episode 4: Redis).</li>
 *   <li>Keys are never evicted, so memory grows with the number of distinct keys
 *       (Episode 5: production hardening).</li>
 * </ul>
 */
public class FixedWindowRateLimiter implements RateLimiter {

    private final long limit;
    private final long windowMillis;
    private final Clock clock;
    private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(long limit, Duration window, Clock clock) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("window must be positive");
        }
        this.limit = limit;
        this.windowMillis = window.toMillis();
        this.clock = clock;
    }

    @Override
    public RateLimitResult tryAcquire(String key) {
        long now = clock.millis();
        long windowStart = now - (now % windowMillis);

        // compute() runs atomically per key, so concurrent requests for the same key
        // can never both read the same count and both get through.
        Window updated = windows.compute(key, (k, current) -> {
            if (current == null || current.start() != windowStart) {
                return new Window(windowStart, 1);
            }
            return new Window(windowStart, current.count() + 1);
        });

        long resetAfterMillis = windowStart + windowMillis - now;
        if (updated.count() > limit) {
            return RateLimitResult.rejected(limit, resetAfterMillis);
        }
        return RateLimitResult.allowed(limit, limit - updated.count(), resetAfterMillis);
    }

    private record Window(long start, long count) {
    }
}

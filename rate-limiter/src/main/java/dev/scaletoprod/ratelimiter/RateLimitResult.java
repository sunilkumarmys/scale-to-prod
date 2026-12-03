package dev.scaletoprod.ratelimiter;

/**
 * Outcome of one {@link RateLimiter#tryAcquire(String)} call.
 *
 * @param allowed           whether the request may go through
 * @param limit             the maximum number of requests per window
 * @param remaining         requests left in the current window (never negative)
 * @param resetAfterMillis  milliseconds until the limit resets for this key
 */
public record RateLimitResult(boolean allowed, long limit, long remaining, long resetAfterMillis) {

    public static RateLimitResult allowed(long limit, long remaining, long resetAfterMillis) {
        return new RateLimitResult(true, limit, remaining, resetAfterMillis);
    }

    public static RateLimitResult rejected(long limit, long resetAfterMillis) {
        return new RateLimitResult(false, limit, 0, resetAfterMillis);
    }
}

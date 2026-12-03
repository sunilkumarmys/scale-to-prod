package dev.scaletoprod.ratelimiter.web;

import dev.scaletoprod.ratelimiter.RateLimitResult;
import dev.scaletoprod.ratelimiter.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Applies the {@link RateLimiter} to every request, keyed by client IP (Episode 1).
 * Later episodes key by user or API key.
 *
 * <p>Every response carries the standard-ish rate limit headers so clients can back off politely:
 * <ul>
 *   <li>{@code X-RateLimit-Limit}: requests allowed per window</li>
 *   <li>{@code X-RateLimit-Remaining}: requests left in this window</li>
 *   <li>{@code X-RateLimit-Reset}: seconds until the window resets</li>
 *   <li>{@code Retry-After}: on HTTP 429 only, seconds to wait before retrying</li>
 * </ul>
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;

    public RateLimitFilter(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        RateLimitResult result = rateLimiter.tryAcquire(clientKey(request));

        long resetSeconds = ceilSeconds(result.resetAfterMillis());
        response.setHeader("X-RateLimit-Limit", String.valueOf(result.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(resetSeconds));

        if (!result.allowed()) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(resetSeconds));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"error\":\"Too Many Requests\",\"retryAfterSeconds\":" + resetSeconds + "}");
            return;
        }

        chain.doFilter(request, response);
    }

    /** Episode 1 keys by IP. Behind a proxy or load balancer this needs X-Forwarded-For (Episode 4). */
    private String clientKey(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    private static long ceilSeconds(long millis) {
        return Math.max(1, (millis + 999) / 1000);
    }
}

package dev.scaletoprod.ratelimiter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Settings under {@code ratelimiter.*} in application.yml.
 *
 * @param limit  maximum requests per key per window
 * @param window length of one window, e.g. 1m or 10s
 */
@ConfigurationProperties(prefix = "ratelimiter")
public record RateLimiterProperties(long limit, Duration window) {
}

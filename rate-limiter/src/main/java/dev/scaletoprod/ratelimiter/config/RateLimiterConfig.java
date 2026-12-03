package dev.scaletoprod.ratelimiter.config;

import dev.scaletoprod.ratelimiter.RateLimiter;
import dev.scaletoprod.ratelimiter.algorithms.FixedWindowRateLimiter;
import dev.scaletoprod.ratelimiter.web.RateLimitFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RateLimiterConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public RateLimiter rateLimiter(RateLimiterProperties properties, Clock clock) {
        return new FixedWindowRateLimiter(properties.limit(), properties.window(), clock);
    }

    /** Only /api/** is rate limited; health checks and static files are left alone. */
    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilter(RateLimiter rateLimiter) {
        FilterRegistrationBean<RateLimitFilter> registration =
                new FilterRegistrationBean<>(new RateLimitFilter(rateLimiter));
        registration.addUrlPatterns("/api/*");
        return registration;
    }
}

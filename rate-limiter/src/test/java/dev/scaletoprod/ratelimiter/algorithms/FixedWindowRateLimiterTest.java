package dev.scaletoprod.ratelimiter.algorithms;

import dev.scaletoprod.ratelimiter.RateLimitResult;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class FixedWindowRateLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-12T10:00:00Z"));
    private final FixedWindowRateLimiter limiter =
            new FixedWindowRateLimiter(3, Duration.ofMinutes(1), clock);

    @Test
    void allowsUpToTheLimitThenRejects() {
        assertThat(limiter.tryAcquire("ip-1").remaining()).isEqualTo(2);
        assertThat(limiter.tryAcquire("ip-1").remaining()).isEqualTo(1);
        assertThat(limiter.tryAcquire("ip-1").remaining()).isEqualTo(0);

        RateLimitResult fourth = limiter.tryAcquire("ip-1");
        assertThat(fourth.allowed()).isFalse();
        assertThat(fourth.resetAfterMillis()).isEqualTo(60_000);
    }

    @Test
    void keysAreLimitedIndependently() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("ip-1");
        }
        assertThat(limiter.tryAcquire("ip-1").allowed()).isFalse();
        assertThat(limiter.tryAcquire("ip-2").allowed()).isTrue();
    }

    @Test
    void counterResetsWhenTheNextWindowStarts() {
        for (int i = 0; i < 4; i++) {
            limiter.tryAcquire("ip-1");
        }
        clock.advance(Duration.ofSeconds(60));
        assertThat(limiter.tryAcquire("ip-1").allowed()).isTrue();
    }

    @Test
    void boundaryBurstLetsTwiceTheLimitThrough() {
        // The flaw that Episode 2 fixes: 3 requests at 10:00:59 and 3 more at 10:01:00
        // all succeed, so 6 requests pass within one second.
        clock.advance(Duration.ofSeconds(59));
        int allowed = 0;
        for (int i = 0; i < 3; i++) {
            if (limiter.tryAcquire("ip-1").allowed()) allowed++;
        }
        clock.advance(Duration.ofSeconds(1));
        for (int i = 0; i < 3; i++) {
            if (limiter.tryAcquire("ip-1").allowed()) allowed++;
        }
        assertThat(allowed).isEqualTo(6);
    }

    @Test
    void neverAllowsMoreThanTheLimitUnderConcurrency() throws Exception {
        FixedWindowRateLimiter strict = new FixedWindowRateLimiter(100, Duration.ofMinutes(1), clock);
        int threads = 16;
        int callsPerThread = 50;
        AtomicInteger allowed = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int t = 0; t < threads; t++) {
                pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < callsPerThread; i++) {
                        if (strict.tryAcquire("hot-key").allowed()) allowed.incrementAndGet();
                    }
                    return null;
                });
            }
            start.countDown();
        } finally {
            pool.shutdown();
            assertThat(pool.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
        }
        assertThat(allowed.get()).isEqualTo(100);
    }

    /** A clock the test can move forward, so we never sleep in tests. */
    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}

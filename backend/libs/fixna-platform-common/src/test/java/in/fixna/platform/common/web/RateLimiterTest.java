package in.fixna.platform.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

/** Fixed-window limiter: quota per key, independent keys, window reset. */
class RateLimiterTest {

    @Test
    void allowsUpToQuotaThenBlocks() {
        var limiter = new RateLimiter(2, Duration.ofMinutes(1));
        assertThat(limiter.tryAcquire("user:a")).isTrue();
        assertThat(limiter.tryAcquire("user:a")).isTrue();
        assertThat(limiter.tryAcquire("user:a")).isFalse();
    }

    @Test
    void keysAreIndependent() {
        var limiter = new RateLimiter(1, Duration.ofMinutes(1));
        assertThat(limiter.tryAcquire("user:a")).isTrue();
        assertThat(limiter.tryAcquire("user:b")).isTrue();
    }

    @Test
    void windowResetsAfterExpiry() {
        var limiter = new RateLimiter(1, Duration.ofMinutes(1));
        long t0 = 1_000_000L;
        assertThat(limiter.tryAcquire("user:a", t0)).isTrue();
        assertThat(limiter.tryAcquire("user:a", t0 + 1_000)).isFalse();
        assertThat(limiter.tryAcquire("user:a", t0 + 61_000)).isTrue();
    }
}

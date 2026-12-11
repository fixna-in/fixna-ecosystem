package in.fixna.platform.consulting.common.web;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Sliding-window limiter: allow, exhaust, reset, isolate by key. */
class RateLimiterTest {

    @Test
    void allowsUpToQuotaThenDenies() {
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(1));

        assertThat(limiter.allow("k")).isTrue();
        assertThat(limiter.allow("k")).isTrue();
        assertThat(limiter.allow("k")).isTrue();
        assertThat(limiter.allow("k")).isFalse();
    }

    @Test
    void deniesAreQuotasPerKey() {
        RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(1));

        assertThat(limiter.allow("a")).isTrue();
        assertThat(limiter.allow("a")).isFalse();
        assertThat(limiter.allow("b")).isTrue();
    }

    @Test
    void windowExpiryResetsQuota() {
        // Deterministic (Chunk 9): time is injected, never slept — the old
        // Thread.sleep(80) against a 50 ms window flaked under CI load.
        RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(1));
        long t0 = 1_000_000_000L;

        assertThat(limiter.allow("k", t0)).isTrue();
        assertThat(limiter.allow("k", t0 + 1_000)).isFalse();
        assertThat(limiter.allow("k", t0 + 60_000_000_000L + 1_000)).isTrue();
    }

    @Test
    void retryAfterHintIsReasonable() {
        RateLimiter limiter = new RateLimiter(1, Duration.ofMinutes(1));

        assertThat(limiter.retryAfterSeconds("absent")).isZero();
        assertThat(limiter.allow("k")).isTrue();
        assertThat(limiter.retryAfterSeconds("k")).isBetween(1L, 60L);
        assertThat(limiter.allow("k")).isFalse();
    }

    @Test
    void constructorRejectsInvalidConfig() {
        assertThatThrownBy(() -> new RateLimiter(0, Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimiter(3, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
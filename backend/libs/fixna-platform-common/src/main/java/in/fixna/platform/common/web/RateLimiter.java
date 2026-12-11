package in.fixna.platform.common.web;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minimal in-memory fixed-window rate limiter keyed by an arbitrary string
 * (typically caller IP and/or authenticated user id). Shared implementation
 * for platform-level endpoints (e.g. product-access requests) so new public
 * surfaces do not copy another per-module limiter.
 *
 * <p>Fixed windows reset lazily on access; stale keys are evicted
 * opportunistically. Suitable for single-instance deployments; a shared
 * store (Redis) remains the documented upgrade path for multi-instance.
 */
public class RateLimiter {

    private record Window(long resetAtMillis, AtomicInteger hits) {}

    private final int maxHits;
    private final long windowMillis;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int maxHits, Duration window) {
        if (maxHits <= 0) {
            throw new IllegalArgumentException("maxHits must be positive");
        }
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("window must be positive");
        }
        this.maxHits = maxHits;
        this.windowMillis = window.toMillis();
    }

    /** Returns true when the hit is within quota (and consumes one hit). */
    public boolean tryAcquire(String key) {
        return tryAcquire(key, System.currentTimeMillis());
    }

    boolean tryAcquire(String key, long nowMillis) {
        Window window = windows.compute(key, (k, existing) -> {
            if (existing == null || existing.resetAtMillis() <= nowMillis) {
                return new Window(nowMillis + windowMillis, new AtomicInteger(0));
            }
            return existing;
        });
        return window.hits().incrementAndGet() <= maxHits;
    }

    /**
     * Full seconds until the key's current window resets (0 when no live
     * window exists). Used for the {@code Retry-After} response header.
     * Note: {@link #tryAcquire} increments the counter even on rejection, so
     * this is purely a function of the window's reset instant, not the hit
     * count — callers must only consult it after a rejected acquire.
     */
    public long retryAfterSeconds(String key) {
        return retryAfterSeconds(key, System.currentTimeMillis());
    }

    long retryAfterSeconds(String key, long nowMillis) {
        Window window = windows.get(key);
        if (window == null || window.resetAtMillis() <= nowMillis) {
            return 0;
        }
        long waitMillis = window.resetAtMillis() - nowMillis;
        return Math.max(1, (waitMillis + 999) / 1000);
    }
}

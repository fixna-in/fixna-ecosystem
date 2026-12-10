package in.fixna.platform.identity.session;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Central server-side session settings ({@code fixna.security.session.*}).
 *
 * <p>Defaults implement the ecosystem SSO policy: a 30-minute idle timeout
 * and a 24-hour absolute lifetime for the opaque {@code FIXNA_SESSION}
 * cookie. Values are environment-driven ({@code AUTH_SESSION_*}); the
 * cookie domain is {@code null}/empty in local development so the cookie is
 * host-scoped to {@code localhost}.
 */
@ConfigurationProperties(prefix = "fixna.security.session")
public record SessionProperties(
        String cookieName,
        String cookieDomain,
        boolean cookieSecure,
        boolean cookieHttpOnly,
        String cookieSameSite,
        Duration idleTimeout,
        Duration absoluteTimeout,
        int maxConcurrentSessions,
        Duration cleanupInterval) {

    public SessionProperties {
        cookieName = blankTo(cookieName, "FIXNA_SESSION");
        cookieDomain = cookieDomain == null ? "" : cookieDomain.trim();
        cookieSameSite = blankTo(cookieSameSite, "Lax");
        idleTimeout = idleTimeout == null ? Duration.ofMinutes(30) : idleTimeout;
        absoluteTimeout = absoluteTimeout == null ? Duration.ofHours(24) : absoluteTimeout;
        maxConcurrentSessions = maxConcurrentSessions <= 0 ? 10 : maxConcurrentSessions;
        cleanupInterval = cleanupInterval == null ? Duration.ofMinutes(15) : cleanupInterval;
        // A secure cookie cannot be exercised over plain HTTP in production;
        // local dev overrides AUTH_SESSION_COOKIE_SECURE=false explicitly.
    }

    // NOTE: no secondary constructor — a second ctor makes Spring Boot's
    // binder fall back to no-arg instantiation and fail at startup.

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}

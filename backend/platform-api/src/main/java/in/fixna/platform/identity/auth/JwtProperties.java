package in.fixna.platform.identity.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT settings for the shared platform identity (fixna.security.jwt.*).
 * Mirrors the property shape used by the per-product APIs so existing
 * environment variables (FIXNA_JWT_SECRET, FIXNA_JWT_ACCESS_TTL,
 * FIXNA_JWT_REFRESH_TTL) keep working after consolidation.
 */
@ConfigurationProperties(prefix = "fixna.security.jwt")
public record JwtProperties(String secret, Duration accessTtl, Duration refreshTtl) {

    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "fixna.security.jwt.secret (FIXNA_JWT_SECRET) must be configured");
        }
        accessTtl = accessTtl == null ? Duration.ofMinutes(15) : accessTtl;
        refreshTtl = refreshTtl == null ? Duration.ofDays(7) : refreshTtl;
    }

    /** Bean-style accessors kept for migrated product code that calls getters. */
    public String getSecret() {
        return secret;
    }

    public Duration getAccessTtl() {
        return accessTtl;
    }

    public Duration getRefreshTtl() {
        return refreshTtl;
    }
}

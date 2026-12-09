package in.fixna.platform.consulting.identity.auth;

import in.fixna.platform.identity.auth.JwtProperties;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private final JwtProperties properties = new JwtProperties(
            "test-secret-that-is-long-enough-for-hs256-minimum-32bytes!!",
            Duration.ofMinutes(15),
            Duration.ofDays(7));
    private final JwtService jwt = new JwtService(properties);

    @Test
    void accessTokenRoundTripsClientIdClaim() {
        java.util.UUID userId = java.util.UUID.randomUUID();
        java.util.UUID tenantId = java.util.UUID.randomUUID();
        java.util.UUID clientId = java.util.UUID.randomUUID();

        String token = jwt.issueAccess(userId, tenantId, "CLIENT_ADMIN", clientId);

        JwtService.VerifiedToken verified = jwt.verify(token, "access");
        assertThat(verified.clientId()).isEqualTo(clientId);
        assertThat(verified.role()).isEqualTo("CLIENT_ADMIN");
    }

    @Test
    void accessTokenRoundTripsTenantAndRole() {
        java.util.UUID userId = java.util.UUID.randomUUID();
        java.util.UUID tenantId = java.util.UUID.randomUUID();

        String token = jwt.issueAccess(userId, tenantId, "CONSULTANT_ADMIN");

        JwtService.VerifiedToken verified = jwt.verify(token, "access");
        assertThat(verified.userId()).isEqualTo(userId);
        assertThat(verified.tenantId()).isEqualTo(tenantId);
        assertThat(verified.role()).isEqualTo("CONSULTANT_ADMIN");
    }

    @Test
    void refreshTokenCannotBeUsedAsAccess() {
        String refresh = jwt.issueRefresh(java.util.UUID.randomUUID(), java.util.UUID.randomUUID());

        assertThatThrownBy(() -> jwt.verify(refresh, "access"))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void tamperedTokenRejected() {
        String token = jwt.issueAccess(java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), "CONSULTANT");
        String tampered = token.substring(0, token.length() - 2) + "ab";

        assertThatThrownBy(() -> jwt.verify(tampered, "access"))
                .isInstanceOf(InvalidTokenException.class);
    }
}

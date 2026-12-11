package in.fixna.platform.identity.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import in.fixna.platform.identity.model.CentralUserSession;
import in.fixna.platform.identity.repository.CentralUserSessionRepository;

/**
 * Central session lifecycle: hashed storage, idle/absolute expiry,
 * revocation (global logout), and the concurrent-session cap.
 */
class SessionServiceTest {

    private CentralUserSessionRepository sessions;
    private SessionService service;

    @BeforeEach
    void setUp() {
        sessions = mock(CentralUserSessionRepository.class);
        SessionProperties properties = new SessionProperties(
                "FIXNA_SESSION", ".fixna.in", true, true, "Lax",
                Duration.ofMinutes(30), Duration.ofHours(24), 2, Duration.ofMinutes(15));
        service = new SessionService(sessions, properties);
        when(sessions.save(any(CentralUserSession.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createStoresOnlyHashedToken() {
        UUID userId = UUID.randomUUID();
        SessionService.CreatedSession created = service.create(userId, "127.0.0.1", "test-agent");
        assertThat(created.rawToken()).isNotBlank();
        assertThat(created.session().getTokenHash())
                .isEqualTo(TokenHasher.hash(created.rawToken()))
                .doesNotContain(created.rawToken());
        assertThat(created.session().getStatus()).isEqualTo(CentralUserSession.STATUS_ACTIVE);
        assertThat(created.session().getExpiresAt()).isAfter(OffsetDateTime.now().plusHours(23));
    }

    @Test
    void validateAcceptsActiveSessionAndSlidesIdleClock() {
        UUID userId = UUID.randomUUID();
        CentralUserSession active = activeSession(userId, OffsetDateTime.now().minusMinutes(5),
                OffsetDateTime.now().plusHours(20));
        String raw = "raw-token-1";
        when(sessions.findByTokenHash(TokenHasher.hash(raw))).thenReturn(Optional.of(active));
        Optional<SessionService.ValidatedSession> result = service.validate(raw);
        assertThat(result).isPresent();
        assertThat(result.get().userId()).isEqualTo(userId);
        assertThat(active.getLastActivityAt()).isAfter(OffsetDateTime.now().minusMinutes(1));
    }

    @Test
    void validateRejectsRevokedSessionFailClosed() {
        UUID userId = UUID.randomUUID();
        CentralUserSession revoked = activeSession(userId, OffsetDateTime.now(), OffsetDateTime.now().plusHours(1));
        revoked.setStatus(CentralUserSession.STATUS_REVOKED);
        String raw = "raw-token-2";
        when(sessions.findByTokenHash(TokenHasher.hash(raw))).thenReturn(Optional.of(revoked));
        assertThat(service.validate(raw)).isEmpty();
    }

    @Test
    void validateExpiresIdleSession() {
        UUID userId = UUID.randomUUID();
        CentralUserSession stale = activeSession(userId, OffsetDateTime.now().minusMinutes(31),
                OffsetDateTime.now().plusHours(20));
        String raw = "raw-token-3";
        when(sessions.findByTokenHash(TokenHasher.hash(raw))).thenReturn(Optional.of(stale));
        assertThat(service.validate(raw)).isEmpty();
        assertThat(stale.getStatus()).isEqualTo(CentralUserSession.STATUS_EXPIRED);
    }

    @Test
    void validateExpiresAbsolutelyExpiredSession() {
        UUID userId = UUID.randomUUID();
        CentralUserSession expired = activeSession(userId, OffsetDateTime.now().minusMinutes(1),
                OffsetDateTime.now().minusSeconds(1));
        String raw = "raw-token-4";
        when(sessions.findByTokenHash(TokenHasher.hash(raw))).thenReturn(Optional.of(expired));
        assertThat(service.validate(raw)).isEmpty();
        assertThat(expired.getStatus()).isEqualTo(CentralUserSession.STATUS_EXPIRED);
    }

    @Test
    void validateRejectsUnknownAndBlankTokens() {
        when(sessions.findByTokenHash(org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        assertThat(service.validate("nope")).isEmpty();
        assertThat(service.validate("")).isEmpty();
        assertThat(service.validate(null)).isEmpty();
    }

    @Test
    void createEnforcesConcurrentCapByRevokingOldest() {
        UUID userId = UUID.randomUUID();
        CentralUserSession oldest = activeSession(userId, OffsetDateTime.now().minusHours(2),
                OffsetDateTime.now().plusHours(22));
        oldest.setCreatedAt(OffsetDateTime.now().minusHours(2));
        when(sessions.countByUserIdAndStatus(userId, CentralUserSession.STATUS_ACTIVE)).thenReturn(2L);
        when(sessions.findFirstByUserIdAndStatusOrderByCreatedAtAsc(userId, CentralUserSession.STATUS_ACTIVE))
                .thenReturn(Optional.of(oldest));
        service.create(userId, "127.0.0.1", "agent");
        assertThat(oldest.getStatus()).isEqualTo(CentralUserSession.STATUS_REVOKED);
        assertThat(oldest.getRevokedAt()).isNotNull();
    }

    @Test
    void revokeByRawTokenFlipsActiveSession() {
        UUID userId = UUID.randomUUID();
        CentralUserSession active = activeSession(userId, OffsetDateTime.now(), OffsetDateTime.now().plusHours(1));
        String raw = "raw-token-5";
        when(sessions.findByTokenHash(TokenHasher.hash(raw))).thenReturn(Optional.of(active));
        when(sessions.findById(active.getId())).thenReturn(Optional.of(active));
        assertThat(service.revokeByRawToken(raw)).isTrue();
        assertThat(active.getStatus()).isEqualTo(CentralUserSession.STATUS_REVOKED);
    }

    private CentralUserSession activeSession(UUID userId, OffsetDateTime lastActivity, OffsetDateTime expiresAt) {
        return CentralUserSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .tokenHash("hash")
                .status(CentralUserSession.STATUS_ACTIVE)
                .createdAt(OffsetDateTime.now().minusHours(1))
                .lastActivityAt(lastActivity)
                .expiresAt(expiresAt)
                .build();
    }
}

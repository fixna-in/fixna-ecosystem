package in.fixna.platform.identity.session;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.identity.model.CentralUserSession;
import in.fixna.platform.identity.repository.CentralUserSessionRepository;

/**
 * Central server-side session authority for the whole Fixna ecosystem.
 *
 * <p>The opaque token lives only in the HttpOnly {@code FIXNA_SESSION}
 * cookie; the database stores its SHA-256 hash. Validation is fail-closed:
 * unknown, revoked, idle-expired, or absolutely-expired tokens resolve to
 * empty — a revoked session can never authenticate again, even if the
 * original cookie value is replayed (mandatory global logout).
 *
 * <p>Idle timeout slides {@code last_activity_at} on each successful
 * validation; the absolute {@code expires_at} never moves.
 */
@Service
public class SessionService {

    private static final Logger LOG = LoggerFactory.getLogger(SessionService.class);

    private final CentralUserSessionRepository sessions;
    private final SessionProperties properties;

    public SessionService(CentralUserSessionRepository sessions, SessionProperties properties) {
        this.sessions = sessions;
        this.properties = properties;
    }

    /** Outcome of session creation: the session row plus the raw token (once). */
    public record CreatedSession(CentralUserSession session, String rawToken) {}

    /** Validated session principal returned by {@link #validate(String)}. */
    public record ValidatedSession(UUID sessionId, UUID userId) {}

    /**
     * Creates a new session for {@code userId} and returns the raw token.
     * Enforces the concurrent-session cap by revoking the oldest active
     * session when the cap is exceeded.
     */
    @Transactional
    public CreatedSession create(UUID userId, String ipAddress, String userAgent) {
        OffsetDateTime now = OffsetDateTime.now();
        enforceConcurrentCap(userId, now);
        String rawToken = TokenHasher.generate();
        CentralUserSession session = CentralUserSession.builder()
                .userId(userId)
                .tokenHash(TokenHasher.hash(rawToken))
                .status(CentralUserSession.STATUS_ACTIVE)
                .ipAddress(truncate(ipAddress, 64))
                .userAgent(truncate(userAgent, 512))
                .createdAt(now)
                .lastActivityAt(now)
                .expiresAt(now.plus(properties.absoluteTimeout()))
                .build();
        CentralUserSession saved = sessions.save(session);
        LOG.info("session_created userId={} sessionId={}", userId, saved.getId());
        return new CreatedSession(saved, rawToken);
    }

    /**
     * Validates a raw cookie token. On success the idle clock is slid
     * ({@code last_activity_at = now}); on idle/absolute expiry the session
     * is flipped to {@code EXPIRED} and empty is returned (fail closed).
     */
    @Transactional
    public Optional<ValidatedSession> validate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        Optional<CentralUserSession> found = sessions.findByTokenHash(TokenHasher.hash(rawToken));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        CentralUserSession session = found.get();
        if (!CentralUserSession.STATUS_ACTIVE.equals(session.getStatus())) {
            return Optional.empty();
        }
        OffsetDateTime now = OffsetDateTime.now();
        boolean absolutelyExpired = !session.getExpiresAt().isAfter(now);
        boolean idleExpired = session.getLastActivityAt() == null
                || session.getLastActivityAt().plus(properties.idleTimeout()).isBefore(now);
        if (absolutelyExpired || idleExpired) {
            session.setStatus(CentralUserSession.STATUS_EXPIRED);
            sessions.save(session);
            LOG.info("session_expired userId={} sessionId={} reason={}",
                    session.getUserId(), session.getId(),
                    absolutelyExpired ? "absolute" : "idle");
            return Optional.empty();
        }
        session.setLastActivityAt(now);
        sessions.save(session);
        return Optional.of(new ValidatedSession(session.getId(), session.getUserId()));
    }

    /** Revokes one session by id (logout / admin action). Idempotent. */
    @Transactional
    public boolean revoke(UUID sessionId) {
        return sessions.findById(sessionId).map(session -> {
            if (CentralUserSession.STATUS_ACTIVE.equals(session.getStatus())) {
                session.setStatus(CentralUserSession.STATUS_REVOKED);
                session.setRevokedAt(OffsetDateTime.now());
                sessions.save(session);
                LOG.info("session_revoked userId={} sessionId={}", session.getUserId(), session.getId());
                return true;
            }
            return false;
        }).orElse(false);
    }

    /** Revokes one session from its raw token (logout path). Idempotent. */
    @Transactional
    public boolean revokeByRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        return sessions.findByTokenHash(TokenHasher.hash(rawToken))
                .map(session -> revoke(session.getId()))
                .orElse(false);
    }

    /** Revokes every active session of a user (global logout everywhere). */
    @Transactional
    public int revokeAllForUser(UUID userId) {
        int revoked = sessions.revokeAllForUser(userId, OffsetDateTime.now());
        if (revoked > 0) {
            LOG.info("sessions_revoked_all userId={} count={}", userId, revoked);
        }
        return revoked;
    }

    /** Lists a user's active sessions (account-security view). */
    @Transactional(readOnly = true)
    public List<CentralUserSession> listActive(UUID userId) {
        return sessions.findByUserIdAndStatusOrderByCreatedAtDesc(userId, CentralUserSession.STATUS_ACTIVE);
    }

    /** Scheduled cleanup: flips elapsed ACTIVE sessions to EXPIRED. */
    @Scheduled(fixedDelayString = "${fixna.security.session.cleanup-interval:PT15M}")
    @Transactional
    public void expireElapsedSessions() {
        int expired = sessions.expireElapsed(OffsetDateTime.now());
        if (expired > 0) {
            LOG.info("session_cleanup_expired count={}", expired);
        }
    }

    private void enforceConcurrentCap(UUID userId, OffsetDateTime now) {
        long active = sessions.countByUserIdAndStatus(userId, CentralUserSession.STATUS_ACTIVE);
        while (active >= properties.maxConcurrentSessions()) {
            Optional<CentralUserSession> oldest =
                    sessions.findFirstByUserIdAndStatusOrderByCreatedAtAsc(userId, CentralUserSession.STATUS_ACTIVE);
            if (oldest.isEmpty()) {
                return;
            }
            CentralUserSession victim = oldest.get();
            victim.setStatus(CentralUserSession.STATUS_REVOKED);
            victim.setRevokedAt(now);
            sessions.save(victim);
            LOG.info("session_revoked_cap userId={} sessionId={}", userId, victim.getId());
            active--;
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}

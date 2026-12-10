package in.fixna.platform.identity.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import in.fixna.platform.identity.model.CentralUserSession;

public interface CentralUserSessionRepository extends JpaRepository<CentralUserSession, UUID> {

    Optional<CentralUserSession> findByTokenHash(String tokenHash);

    List<CentralUserSession> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, String status);

    long countByUserIdAndStatus(UUID userId, String status);

    /** Oldest active session of a user (concurrent-session cap eviction). */
    Optional<CentralUserSession> findFirstByUserIdAndStatusOrderByCreatedAtAsc(UUID userId, String status);

    /** Global logout / revoke-all: flips every active session of the user. */
    @Modifying
    @Query("UPDATE CentralUserSession s SET s.status = 'REVOKED', s.revokedAt = :now "
            + "WHERE s.userId = :userId AND s.status = 'ACTIVE'")
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") OffsetDateTime now);

    /** Cleanup sweep: ACTIVE rows whose absolute expiry has passed. */
    @Modifying
    @Query("UPDATE CentralUserSession s SET s.status = 'EXPIRED' "
            + "WHERE s.status = 'ACTIVE' AND s.expiresAt < :now")
    int expireElapsed(@Param("now") OffsetDateTime now);
}

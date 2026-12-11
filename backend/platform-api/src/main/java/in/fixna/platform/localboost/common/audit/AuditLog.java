package in.fixna.platform.localboost.common.audit;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Audit log row (V6 {@code audit_logs}). Written by
 * {@link PersistedAuditPublisher}; read by the platform admin viewer.
 * Metadata is stored as JSONB text â€” never secrets or tokens.
 */
@Entity(name = "LocalboostAuditLog")
@Table(name = "audit_logs", schema = "localboost")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    private UUID id;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(name = "resource_type", length = 100)
    private String resourceType;

    @Column(name = "resource_id")
    private UUID resourceId;

    // JSON text bound as jsonb (see CentralIdentityAuditEvent): without
    // @JdbcTypeCode(SqlTypes.JSON) Hibernate binds VARCHAR and PostgreSQL
    // rejects inserts into the jsonb column.
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = OffsetDateTime.now();
    }
}

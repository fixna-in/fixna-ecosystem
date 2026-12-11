package in.fixna.platform.identity.model;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Identity/security audit event ({@code platform.identity_audit_events}).
 * Records registration, login, logout, tenant/membership/entitlement and
 * invitation events with the request correlation id. Never carries secrets,
 * passwords, tokens, or sensitive personal data.
 */
@Entity(name = "CentralIdentityAuditEvent")
@Table(name = "identity_audit_events", schema = "platform")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CentralIdentityAuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "product_code", length = 64)
    private String productCode;

    @Column(name = "request_id", length = 64)
    private String requestId;

    // JSON text bound as jsonb: without @JdbcTypeCode(SqlTypes.JSON) Hibernate
    // binds a String as VARCHAR and PostgreSQL rejects the INSERT
    // ("column detail is of type jsonb but expression is of type character
    // varying"), which broke every identity audit write (incl. login).
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detail", columnDefinition = "jsonb")
    private String detail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
    }
}

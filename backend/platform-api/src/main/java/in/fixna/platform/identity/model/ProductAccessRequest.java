package in.fixna.platform.identity.model;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Central product-access / assistance request
 * ({@code platform.product_access_requests}, Flyway platform V6).
 *
 * <p>Submitted by an authenticated Fixna user from a product landing page.
 * The owning user and contact email are derived server-side from the central
 * session at submission time; status transitions are operator-controlled
 * backend operations (no client-settable status in v1).
 */
@Entity(name = "ProductAccessRequest")
@Table(name = "product_access_requests", schema = "platform")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductAccessRequest {

    public static final String TYPE_PRODUCT_ONBOARDING = "PRODUCT_ONBOARDING";
    public static final String TYPE_PRODUCT_ACCESS = "PRODUCT_ACCESS";
    public static final String TYPE_PRODUCT_INFORMATION = "PRODUCT_INFORMATION";
    public static final String TYPE_PRICING_ENQUIRY = "PRICING_ENQUIRY";
    public static final String TYPE_TECHNICAL_ASSISTANCE = "TECHNICAL_ASSISTANCE";
    public static final String TYPE_OTHER = "OTHER";

    public static final String STATUS_SUBMITTED = "SUBMITTED";
    public static final String STATUS_UNDER_REVIEW = "UNDER_REVIEW";
    public static final String STATUS_NEEDS_INFORMATION = "NEEDS_INFORMATION";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";
    public static final String STATUS_CLOSED = "CLOSED";

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "request_type", nullable = false, length = 32)
    private String requestType;

    @Column(name = "organization_name", length = 255)
    private String organizationName;

    @Column(name = "contact_name", nullable = false, length = 120)
    private String contactName;

    @Column(name = "contact_email", nullable = false, length = 320)
    private String contactEmail;

    @Column(length = 40)
    private String phone;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private Boolean consent;

    @Column(nullable = false, length = 24)
    private String status;

    @Column(name = "assigned_to")
    private UUID assignedTo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null || status.isBlank()) {
            status = STATUS_SUBMITTED;
        }
        if (consent == null) {
            consent = Boolean.FALSE;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

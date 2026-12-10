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
import jakarta.persistence.UniqueConstraint;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tenant ↔ product entitlement ({@code platform.tenant_product_entitlements}).
 * An entitlement makes a product available to a tenant; it never by itself
 * authorizes a specific user (membership + role are still required).
 */
@Entity(name = "CentralTenantProductEntitlement")
@Table(name = "tenant_product_entitlements", schema = "platform",
        uniqueConstraints = @UniqueConstraint(name = "uk_tenant_product",
                columnNames = {"tenant_id", "product_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CentralTenantProductEntitlement {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DISABLED = "DISABLED";
    public static final String STATUS_EXPIRED = "EXPIRED";
    public static final String STATUS_TRIAL = "TRIAL";

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "entitlement_status", nullable = false, length = 20)
    private String entitlementStatus;

    @Column(name = "effective_from", nullable = false)
    private OffsetDateTime effectiveFrom;

    @Column(name = "effective_until")
    private OffsetDateTime effectiveUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /** True when the entitlement currently permits product use. */
    public boolean isCurrentlyEffective(OffsetDateTime now) {
        boolean statusAllows = STATUS_ACTIVE.equals(entitlementStatus) || STATUS_TRIAL.equals(entitlementStatus);
        boolean started = effectiveFrom == null || !effectiveFrom.isAfter(now);
        boolean notEnded = effectiveUntil == null || effectiveUntil.isAfter(now);
        return statusAllows && started && notEnded;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (effectiveFrom == null) {
            effectiveFrom = now;
        }
        if (entitlementStatus == null || entitlementStatus.isBlank()) {
            entitlementStatus = STATUS_ACTIVE;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

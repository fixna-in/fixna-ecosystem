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
import jakarta.persistence.UniqueConstraint;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Product-scoped role assignment ({@code platform.tenant_membership_roles}).
 * {@code roleCode} is one of {@code OWNER/ADMIN/MANAGER/MEMBER/VIEWER}
 * (central vocabulary, validated in the service layer). The same membership
 * may hold different roles for different products; there is deliberately no
 * global role that grants administrator access across products.
 */
@Entity(name = "CentralTenantMembershipRole")
@Table(name = "tenant_membership_roles", schema = "platform",
        uniqueConstraints = @UniqueConstraint(name = "uk_membership_product_role",
                columnNames = {"membership_id", "product_id", "role_code"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CentralTenantMembershipRole {

    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_MANAGER = "MANAGER";
    public static final String ROLE_MEMBER = "MEMBER";
    public static final String ROLE_VIEWER = "VIEWER";

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "membership_id", nullable = false)
    private UUID membershipId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "role_code", nullable = false, length = 32)
    private String roleCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
    }
}

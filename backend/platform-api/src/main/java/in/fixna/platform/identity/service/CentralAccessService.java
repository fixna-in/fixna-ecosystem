package in.fixna.platform.identity.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.model.CentralTenantProductEntitlement;
import in.fixna.platform.identity.repository.CentralProductRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository;
import in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;

/**
 * Central three-layer authorization for the Fixna ecosystem:
 *
 * <ol>
 *   <li><b>Authentication</b> — a validated central session (or Bearer token)
 *       identifies the user. Handled by the security filters.</li>
 *   <li><b>Tenant membership + product entitlement</b> — the user must belong
 *       to the tenant ({@code ACTIVE} membership) and the tenant must hold a
 *       currently-effective entitlement for the product.</li>
 *   <li><b>Product-scoped role</b> — the membership must carry a role for
 *       that product meeting the required level.</li>
 * </ol>
 *
 * <p>Every check is fail-closed and server-side: tenant/product ids from the
 * client are unverified hints, re-validated on each call. Central
 * registration alone never grants product data access.
 */
@Service
public class CentralAccessService {

    /** Central role vocabulary (highest privilege first). */
    public static final List<String> ROLE_PRECEDENCE =
            List.of("OWNER", "ADMIN", "MANAGER", "MEMBER", "VIEWER");

    private static final Set<String> KNOWN_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "MEMBER", "VIEWER");

    private final CentralTenantRepository tenants;
    private final CentralProductRepository products;
    private final CentralTenantMembershipRepository memberships;
    private final CentralTenantProductEntitlementRepository entitlements;
    private final CentralTenantMembershipRoleRepository roles;

    public CentralAccessService(CentralTenantRepository tenants, CentralProductRepository products,
            CentralTenantMembershipRepository memberships,
            CentralTenantProductEntitlementRepository entitlements,
            CentralTenantMembershipRoleRepository roles) {
        this.tenants = tenants;
        this.products = products;
        this.memberships = memberships;
        this.entitlements = entitlements;
        this.roles = roles;
    }

    /** Resolves an active product or fails closed (404 PRODUCT_NOT_FOUND). */
    @Transactional(readOnly = true)
    public CentralProduct requireProduct(String productCode) {
        String code = normalizeCode(productCode);
        return products.findByProductCode(code)
                .filter(p -> CentralProduct.STATUS_ACTIVE.equals(p.getStatus()))
                .orElseThrow(() -> new FixnaException("PRODUCT_NOT_FOUND", HttpStatus.NOT_FOUND,
                        "Product not found: " + code));
    }

    /** Resolves a product by id (invitation joins). Fails closed. */
    @Transactional(readOnly = true)
    public CentralProduct requireProductById(UUID productId) {
        return products.findById(productId)
                .orElseThrow(() -> new FixnaException("PRODUCT_NOT_FOUND", HttpStatus.NOT_FOUND,
                        "Product not found."));
    }

    /** Resolves an active tenant or fails closed (404 TENANT_NOT_FOUND). */
    @Transactional(readOnly = true)
    public CentralTenant requireTenant(UUID tenantId) {
        return tenants.findById(tenantId)
                .filter(t -> CentralTenant.STATUS_ACTIVE.equals(t.getStatus()))
                .orElseThrow(() -> new FixnaException("TENANT_NOT_FOUND", HttpStatus.NOT_FOUND,
                        "Tenant not found."));
    }

    /**
     * Layer 2a: ACTIVE membership required. Throws 403
     * TENANT_MEMBERSHIP_REQUIRED — deliberately indistinguishable, so tenant
     * existence is not leaked to non-members.
     */
    @Transactional(readOnly = true)
    public CentralTenantMembership requireMembership(UUID tenantId, UUID userId) {
        return memberships.findByTenantIdAndUserId(tenantId, userId)
                .filter(m -> CentralTenantMembership.STATUS_ACTIVE.equals(m.getStatus()))
                .orElseThrow(() -> new FixnaException("TENANT_MEMBERSHIP_REQUIRED", HttpStatus.FORBIDDEN,
                        "You do not belong to this tenant."));
    }

    /** Layer 2b: currently-effective product entitlement required. */
    @Transactional(readOnly = true)
    public CentralTenantProductEntitlement requireEntitlement(UUID tenantId, UUID productId) {
        OffsetDateTime now = OffsetDateTime.now();
        return entitlements.findByTenantIdAndProductId(tenantId, productId)
                .filter(e -> e.isCurrentlyEffective(now))
                .orElseThrow(() -> new FixnaException("PRODUCT_NOT_ENTITLED", HttpStatus.FORBIDDEN,
                        "This tenant is not entitled to the requested product."));
    }

    /** Layer 3: requires at least {@code minimumRole}; returns granted roles. */
    @Transactional(readOnly = true)
    public Set<String> requireRole(UUID membershipId, UUID productId, String minimumRole) {
        Set<String> granted = rolesFor(membershipId, productId);
        requireRoleLevel(granted, minimumRole);
        return granted;
    }

    /** All role codes a membership holds for one product (empty if none). */
    @Transactional(readOnly = true)
    public Set<String> rolesFor(UUID membershipId, UUID productId) {
        return roles.findByMembershipIdAndProductId(membershipId, productId).stream()
                .map(CentralTenantMembershipRole::getRoleCode)
                .collect(java.util.stream.Collectors.toSet());
    }

    /** Full three-layer check for one (user, tenant, product, minimum role). */
    @Transactional(readOnly = true)
    public boolean hasProductAccess(UUID userId, UUID tenantId, String productCode, String minimumRole) {
        try {
            CentralProduct product = requireProduct(productCode);
            CentralTenantMembership membership = requireMembership(tenantId, userId);
            requireEntitlement(tenantId, product.getId());
            requireRole(membership.getId(), product.getId(), minimumRole);
            return true;
        } catch (FixnaException denied) {
            return false;
        }
    }

    /** Validates a central role code (OWNER/ADMIN/MANAGER/MEMBER/VIEWER). */
    public static boolean isKnownRole(String roleCode) {
        return roleCode != null && KNOWN_ROLES.contains(roleCode.trim().toUpperCase());
    }

    /** Highest-precedence role among {@code granted}, or null when empty. */
    public static String highestRole(Set<String> granted) {
        for (String candidate : ROLE_PRECEDENCE) {
            if (granted.contains(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private void requireRoleLevel(Set<String> granted, String minimumRole) {
        String minimum = minimumRole == null || minimumRole.isBlank()
                ? CentralTenantMembershipRole.ROLE_VIEWER
                : minimumRole.trim().toUpperCase();
        int minimumIndex = ROLE_PRECEDENCE.indexOf(minimum);
        if (minimumIndex < 0) {
            throw new FixnaException("INVALID_ROLE", HttpStatus.BAD_REQUEST, "Unknown role: " + minimumRole);
        }
        for (String role : granted) {
            int idx = ROLE_PRECEDENCE.indexOf(role == null ? "" : role.trim().toUpperCase());
            if (idx >= 0 && idx <= minimumIndex) {
                return;
            }
        }
        throw new FixnaException("INSUFFICIENT_ROLE", HttpStatus.FORBIDDEN,
                "Your role does not permit this operation.");
    }

    private static String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }
}

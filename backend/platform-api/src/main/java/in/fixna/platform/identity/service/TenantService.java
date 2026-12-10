package in.fixna.platform.identity.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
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
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository;
import in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;

/**
 * Central tenant registry, membership, and entitlement management.
 *
 * <p>Onboarding ({@link #createTenant}) is one transaction: tenant row +
 * creator membership + product entitlement + OWNER role for the creator.
 * Product modules keep their own tenant rows; the central registry is the
 * cross-product authority for "does this user belong to this tenant and is
 * this tenant entitled to this product".
 */
@Service
public class TenantService {

    private final CentralTenantRepository tenants;
    private final CentralTenantMembershipRepository memberships;
    private final CentralTenantProductEntitlementRepository entitlements;
    private final CentralTenantMembershipRoleRepository roles;
    private final CentralAccessService access;
    private final SecurityAuditService audit;

    public TenantService(CentralTenantRepository tenants,
            CentralTenantMembershipRepository memberships,
            CentralTenantProductEntitlementRepository entitlements,
            CentralTenantMembershipRoleRepository roles,
            CentralAccessService access, SecurityAuditService audit) {
        this.tenants = tenants;
        this.memberships = memberships;
        this.entitlements = entitlements;
        this.roles = roles;
        this.access = access;
        this.audit = audit;
    }

    public record OnboardingResult(CentralTenant tenant, CentralTenantMembership membership,
                                   boolean alreadyExisted) {}

    /** Creates a tenant, enrolls creator as OWNER, grants entitlement — atomically. */
    @Transactional
    public OnboardingResult createTenant(UUID creatorUserId, String tenantName, String productCode) {
        CentralProduct product = access.requireProduct(productCode);
        String code = deriveTenantCode(tenantName);
        if (tenants.existsByTenantCode(code)) {
            throw new FixnaException("TENANT_CODE_TAKEN", HttpStatus.CONFLICT,
                    "A tenant with this name already exists. Choose a different name.");
        }
        CentralTenant tenant = tenants.save(CentralTenant.builder()
                .tenantCode(code).tenantName(tenantName.trim())
                .status(CentralTenant.STATUS_ACTIVE).createdBy(creatorUserId).build());
        CentralTenantMembership membership = memberships.save(CentralTenantMembership.builder()
                .tenantId(tenant.getId()).userId(creatorUserId)
                .status(CentralTenantMembership.STATUS_ACTIVE).build());
        entitlements.save(CentralTenantProductEntitlement.builder()
                .tenantId(tenant.getId()).productId(product.getId())
                .entitlementStatus(CentralTenantProductEntitlement.STATUS_ACTIVE)
                .effectiveFrom(OffsetDateTime.now()).build());
        assignRole(membership.getId(), product.getId(), CentralTenantMembershipRole.ROLE_OWNER);
        audit.record("TENANT_CREATED", creatorUserId, tenant.getId(), product.getProductCode());
        return new OnboardingResult(tenant, membership, false);
    }

    /** Ensures membership (idempotent) and optionally a product role. */
    @Transactional
    public CentralTenantMembership ensureMembership(UUID tenantId, UUID userId, String productCode, String roleCode) {
        access.requireTenant(tenantId);
        CentralProduct product = access.requireProduct(productCode);
        CentralTenantMembership membership = memberships.findByTenantIdAndUserId(tenantId, userId)
                .orElseGet(() -> memberships.save(CentralTenantMembership.builder()
                        .tenantId(tenantId).userId(userId)
                        .status(CentralTenantMembership.STATUS_ACTIVE).build()));
        if (!CentralTenantMembership.STATUS_ACTIVE.equals(membership.getStatus())) {
            membership.setStatus(CentralTenantMembership.STATUS_ACTIVE);
            membership = memberships.save(membership);
        }
        if (roleCode != null && !roleCode.isBlank()) {
            assignRole(membership.getId(), product.getId(), normalizeRole(roleCode));
        }
        return membership;
    }

    /** Grants/updates a tenant's product entitlement (admin-checked at controller). */
    @Transactional
    public CentralTenantProductEntitlement grantEntitlement(UUID tenantId, String productCode,
            String status, OffsetDateTime effectiveUntil, UUID actorUserId) {
        access.requireTenant(tenantId);
        CentralProduct product = access.requireProduct(productCode);
        String normalizedStatus = status == null || status.isBlank()
                ? CentralTenantProductEntitlement.STATUS_ACTIVE : status.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ACTIVE", "DISABLED", "EXPIRED", "TRIAL").contains(normalizedStatus)) {
            throw new FixnaException("INVALID_ENTITLEMENT_STATUS", HttpStatus.BAD_REQUEST,
                    "Unknown entitlement status: " + status);
        }
        CentralTenantProductEntitlement entitlement = entitlements
                .findByTenantIdAndProductId(tenantId, product.getId())
                .orElseGet(() -> CentralTenantProductEntitlement.builder()
                        .tenantId(tenantId).productId(product.getId())
                        .effectiveFrom(OffsetDateTime.now()).build());
        entitlement.setEntitlementStatus(normalizedStatus);
        if (effectiveUntil != null) {
            entitlement.setEffectiveUntil(effectiveUntil);
        }
        CentralTenantProductEntitlement saved = entitlements.save(entitlement);
        audit.record("ENTITLEMENT_CHANGED", actorUserId, tenantId, product.getProductCode());
        return saved;
    }

    /** Assigns (idempotently) a product-scoped role to a membership. */
    @Transactional
    public CentralTenantMembershipRole assignRole(UUID membershipId, UUID productId, String roleCode) {
        String role = normalizeRole(roleCode);
        return roles.findByMembershipIdAndProductIdAndRoleCode(membershipId, productId, role)
                .orElseGet(() -> roles.save(CentralTenantMembershipRole.builder()
                        .membershipId(membershipId).productId(productId).roleCode(role).build()));
    }

    /** Revokes a membership (soft delete; audit history retained). */
    @Transactional
    public void revokeMembership(UUID tenantId, UUID userId, UUID actorUserId) {
        CentralTenantMembership membership = memberships.findByTenantIdAndUserId(tenantId, userId)
                .orElseThrow(() -> new FixnaException("MEMBERSHIP_NOT_FOUND", HttpStatus.NOT_FOUND,
                        "Membership not found."));
        membership.setStatus(CentralTenantMembership.STATUS_REVOKED);
        memberships.save(membership);
        audit.record("MEMBERSHIP_REVOKED", actorUserId, tenantId, null);
    }

    @Transactional(readOnly = true)
    public List<CentralTenantMembership> membershipsOfUser(UUID userId) {
        return memberships.findByUserIdAndStatus(userId, CentralTenantMembership.STATUS_ACTIVE);
    }

    @Transactional(readOnly = true)
    public List<CentralTenantProductEntitlement> entitlementsOfTenant(UUID tenantId) {
        return entitlements.findByTenantId(tenantId);
    }

    /** Slugged tenant code derived from the display name (collision-safe suffix). */
    static String deriveTenantCode(String tenantName) {
        String slug = tenantName == null ? "tenant" : tenantName.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.isBlank()) {
            slug = "tenant";
        }
        if (slug.length() > 48) {
            slug = slug.substring(0, 48);
        }
        return slug + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String normalizeRole(String roleCode) {
        String role = roleCode == null ? "" : roleCode.trim().toUpperCase(Locale.ROOT);
        if (!CentralAccessService.isKnownRole(role)) {
            throw new FixnaException("INVALID_ROLE", HttpStatus.BAD_REQUEST, "Unknown role: " + roleCode);
        }
        return role;
    }
}

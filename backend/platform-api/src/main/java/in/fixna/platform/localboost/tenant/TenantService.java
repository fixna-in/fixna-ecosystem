package in.fixna.platform.localboost.tenant;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.localboost.common.audit.AuditEvent;
import in.fixna.platform.localboost.common.audit.AuditPublisher;
import in.fixna.platform.localboost.tenant.dto.MembershipResponse;
import in.fixna.platform.localboost.tenant.dto.TenantResponse;

/**
 * Tenant application service (fully-central auth,
 * CENTRAL_AUTH_PROGRESS.md Chunk 5). All tenant/membership state lives in
 * the central {@code platform.*} registry; tenant scope always comes from
 * the {@link TenantContext} populated by
 * {@code CentralProductContextFilter} with CENTRAL ids — never from params.
 */
@Service
public class TenantService {

    private static final Logger LOG = LoggerFactory.getLogger(TenantService.class);
    static final String PRODUCT_CODE = "LOCALBOOST";

    private final CentralTenantRepository tenants;
    private final CentralTenantMembershipRepository memberships;
    private final UserRepository users;
    private final CentralAccessService access;
    private final in.fixna.platform.identity.service.TenantService onboarding;
    private final AuditPublisher audit;

    public TenantService(
            CentralTenantRepository tenants,
            CentralTenantMembershipRepository memberships,
            UserRepository users,
            CentralAccessService access,
            in.fixna.platform.identity.service.TenantService onboarding,
            AuditPublisher audit) {
        this.tenants = tenants;
        this.memberships = memberships;
        this.users = users;
        this.access = access;
        this.onboarding = onboarding;
        this.audit = audit;
    }

    /** Returns the caller's current (central) tenant. Scope from context only. */
    @Transactional(readOnly = true)
    public TenantResponse current() {
        UUID tenantId = TenantContext.requireTenantId();
        CentralTenant tenant = tenants.findById(tenantId)
                .orElseThrow(() -> new FixnaException(
                        "TENANT_NOT_FOUND", HttpStatus.NOT_FOUND, "Tenant not found"));
        return TenantResponse.from(tenant);
    }

    /**
     * Creates an additional central tenant entitled to LOCALBOOST; caller
     * becomes its OWNER (central onboarding transaction).
     */
    @Transactional
    public TenantResponse create(String name) {
        UUID userId = TenantContext.requireUserId();
        if (name == null || name.isBlank()) {
            throw new FixnaException(
                    "VALIDATION_FAILED", HttpStatus.BAD_REQUEST, "Tenant name is required");
        }
        CentralTenant tenant = onboarding.createTenant(userId, name.trim(), PRODUCT_CODE).tenant();

        LOG.info("Tenant created tenantId={} userId={}", tenant.getId(), userId);
        audit.publish(new AuditEvent(
                "tenant.created", tenant.getId(), userId, "tenant", tenant.getId().toString(),
                Map.of(), null));
        return TenantResponse.from(tenant);
    }

    /** Lists ACTIVE members of the caller's tenant. Admin-only. */
    @Transactional(readOnly = true)
    public List<MembershipResponse> members() {
        TenantContext.requireAdmin();
        UUID tenantId = TenantContext.requireTenantId();
        CentralProduct product = access.requireProduct(PRODUCT_CODE);
        return memberships.findByTenantId(tenantId).stream()
                .filter(m -> CentralTenantMembership.STATUS_ACTIVE.equals(m.getStatus()))
                .map(m -> MembershipResponse.of(
                        m,
                        users.findById(m.getUserId()).map(u -> u.getEmail()).orElse("unknown"),
                        highestLocalboostRole(m, product)))
                .toList();
    }

    /**
     * Revokes a member's tenant membership (central soft-revoke; audit history
     * retained). Admin-only; the last ACTIVE OWNER cannot be revoked.
     */
    @Transactional
    public void removeMember(UUID memberUserId) {
        TenantContext.requireAdmin();
        UUID tenantId = TenantContext.requireTenantId();
        UUID actorUserId = TenantContext.requireUserId();
        CentralTenantMembership membership = memberships
                .findByTenantIdAndUserId(tenantId, memberUserId)
                .filter(m -> CentralTenantMembership.STATUS_ACTIVE.equals(m.getStatus()))
                .orElseThrow(() -> new FixnaException(
                        "MEMBERSHIP_NOT_FOUND", HttpStatus.NOT_FOUND, "Membership not found"));
        CentralProduct product = access.requireProduct(PRODUCT_CODE);
        if (CentralTenantMembershipRole.ROLE_OWNER.equals(highestLocalboostRole(membership, product))) {
            long owners = memberships.findByTenantId(tenantId).stream()
                    .filter(m -> CentralTenantMembership.STATUS_ACTIVE.equals(m.getStatus()))
                    .filter(m -> CentralTenantMembershipRole.ROLE_OWNER.equals(
                            highestLocalboostRole(m, product)))
                    .count();
            if (owners <= 1) {
                throw new FixnaException(
                        "LAST_OWNER", HttpStatus.CONFLICT, "Cannot remove the last owner");
            }
        }
        onboarding.revokeMembership(tenantId, memberUserId, actorUserId);
        audit.publish(new AuditEvent(
                "tenant.member_removed", tenantId, actorUserId, "membership",
                memberUserId.toString(), Map.of(), null));
    }

    /** Highest central LOCALBOOST role for a membership, or null when none. */
    private String highestLocalboostRole(CentralTenantMembership membership, CentralProduct product) {
        return CentralAccessService.highestRole(access.rolesFor(membership.getId(), product.getId()));
    }
}

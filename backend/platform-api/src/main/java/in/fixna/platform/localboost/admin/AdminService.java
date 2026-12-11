package in.fixna.platform.localboost.admin;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.billing.PlanCode;
import in.fixna.platform.billing.Subscription;
import in.fixna.platform.billing.SubscriptionService;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.localboost.tenant.dto.MembershipResponse;

/**
 * Platform administration service (fully-central auth,
 * CENTRAL_AUTH_PROGRESS.md Chunk 5). Gated by {@link PlatformAdminGate}
 * (central tenant-code allowlist) — never by a client parameter or a tenant
 * membership role. Tenant/member state is central {@code platform.*}.
 */
@Service
public class AdminService {

    private static final String PRODUCT_CODE = "LOCALBOOST";

    private final CentralTenantRepository tenants;
    private final CentralTenantMembershipRepository memberships;
    private final UserRepository users;
    private final CentralAccessService access;
    private final PlatformAdminGate gate;
    private final SubscriptionService subscriptions;

    public AdminService(
            CentralTenantRepository tenants,
            CentralTenantMembershipRepository memberships,
            UserRepository users,
            CentralAccessService access,
            PlatformAdminGate gate,
            SubscriptionService subscriptions) {
        this.tenants = tenants;
        this.memberships = memberships;
        this.users = users;
        this.access = access;
        this.gate = gate;
        this.subscriptions = subscriptions;
    }

    /** Lists central tenants for operations support. Platform admins only. */
    @Transactional(readOnly = true)
    public List<TenantSummary> listTenants(int page, int size) {
        gate.requirePlatformAdmin();
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);
        return tenants.findAll(PageRequest.of(safePage, safeSize)).stream()
                .map(TenantSummary::from)
                .toList();
    }

    /** Lists memberships of any central tenant. Platform admins only. */
    @Transactional(readOnly = true)
    public List<MembershipResponse> listMembers(UUID tenantId) {
        gate.requirePlatformAdmin();
        if (tenantId == null) {
            throw new FixnaException("TENANT_REQUIRED", HttpStatus.BAD_REQUEST, "tenantId is required");
        }
        CentralProduct product = access.requireProduct(PRODUCT_CODE);
        return memberships.findByTenantId(tenantId).stream()
                .map(m -> MembershipResponse.of(
                        m,
                        users.findById(m.getUserId()).map(u -> u.getEmail()).orElse("unknown"),
                        CentralAccessService.highestRole(access.rolesFor(m.getId(), product.getId()))))
                .toList();
    }

    /** Sets any tenant's plan. Platform admins only; no payment provider. */
    @Transactional
    public Subscription updatePlan(UUID tenantId, String planCodeRaw) {
        gate.requirePlatformAdmin();
        if (tenantId == null) {
            throw new FixnaException("TENANT_REQUIRED", HttpStatus.BAD_REQUEST, "tenantId is required");
        }
        return subscriptions.updatePlan(tenantId, parsePlanCode(planCodeRaw));
    }

    /** Rejects unknown plan codes instead of silently defaulting. */
    static PlanCode parsePlanCode(String planCodeRaw) {
        if (planCodeRaw == null || planCodeRaw.isBlank()) {
            throw new FixnaException(
                    "PLAN_CODE_REQUIRED", HttpStatus.BAD_REQUEST, "planCode is required");
        }
        try {
            return PlanCode.valueOf(planCodeRaw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new FixnaException(
                    "INVALID_PLAN_CODE",
                    HttpStatus.BAD_REQUEST,
                    "Unknown plan code: " + planCodeRaw.trim());
        }
    }

    /** Minimal tenant summary for platform admin listings. */
    public record TenantSummary(UUID id, String name) {
        public static TenantSummary from(CentralTenant tenant) {
            return new TenantSummary(tenant.getId(), tenant.getTenantName());
        }
    }
}

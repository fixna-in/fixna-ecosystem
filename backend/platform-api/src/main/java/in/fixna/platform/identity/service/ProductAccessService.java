package in.fixna.platform.identity.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.dto.ProductDiscoveryDtos;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantInvitation;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.model.ProductAccessRequest;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralTenantInvitationRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.ProductAccessRequestRepository;

/**
 * Computes the explicit per-user access state for one product — the single
 * source the product shells use for landing-page status and access-aware
 * navigation. Read-only; operational authorization remains enforced
 * independently by each product module.
 *
 * <p>Priority: ACTIVE &gt; ACCESS_REQUESTED &gt; INVITATION_PENDING &gt;
 * MEMBERSHIP_INACTIVE / ENTITLEMENT_INACTIVE &gt; ONBOARDING_REQUIRED &gt;
 * DISCOVERY_ONLY. Roles/permissions listed are exactly those granted;
 * nothing is invented.
 */
@Service
public class ProductAccessService {

    public static final String STATE_DISCOVERY_ONLY = "DISCOVERY_ONLY";
    public static final String STATE_ONBOARDING_REQUIRED = "ONBOARDING_REQUIRED";
    public static final String STATE_ACCESS_REQUESTED = "ACCESS_REQUESTED";
    public static final String STATE_ACTIVE = "ACTIVE";
    public static final String STATE_ENTITLEMENT_INACTIVE = "ENTITLEMENT_INACTIVE";
    public static final String STATE_MEMBERSHIP_INACTIVE = "MEMBERSHIP_INACTIVE";
    public static final String STATE_INVITATION_PENDING = "INVITATION_PENDING";

    public static final String ACTION_REQUEST_ACCESS = "REQUEST_ACCESS";
    public static final String ACTION_CREATE_TENANT = "CREATE_TENANT";
    public static final String ACTION_ACCEPT_INVITATION = "ACCEPT_INVITATION";
    public static final String ACTION_OPEN_WORKSPACE = "OPEN_WORKSPACE";
    public static final String ACTION_NONE = "NONE";

    private static final List<String> OPEN_REQUEST_STATUSES =
            List.of(ProductAccessRequest.STATUS_SUBMITTED, ProductAccessRequest.STATUS_UNDER_REVIEW);
    private static final String MIN_ROLE = CentralTenantMembershipRole.ROLE_VIEWER;

    private final CentralAccessService access;
    private final CentralTenantMembershipRepository memberships;
    private final CentralTenantProductEntitlementRepository entitlements;
    private final CentralTenantRepository tenants;
    private final CentralTenantInvitationRepository invitations;
    private final ProductAccessRequestRepository requests;

    public ProductAccessService(CentralAccessService access,
            CentralTenantMembershipRepository memberships,
            CentralTenantProductEntitlementRepository entitlements,
            CentralTenantRepository tenants,
            CentralTenantInvitationRepository invitations,
            ProductAccessRequestRepository requests) {
        this.access = access;
        this.memberships = memberships;
        this.entitlements = entitlements;
        this.tenants = tenants;
        this.invitations = invitations;
        this.requests = requests;
    }

    /**
     * Access state for {@code productCode}. A supplied {@code tenantId} must
     * be one of the caller's memberships (403 otherwise, without leaking
     * tenant existence); otherwise all of the caller's tenants are evaluated.
     */
    @Transactional(readOnly = true)
    public ProductDiscoveryDtos.ProductAccessState accessFor(UUID userId, User user,
            String productCode, UUID tenantId) {
        CentralProduct product = access.requireProduct(productCode);
        OffsetDateTime now = OffsetDateTime.now();

        List<CentralTenantMembership> userMemberships = memberships.findByUserId(userId);
        if (tenantId != null) {
            boolean member = userMemberships.stream()
                    .anyMatch(m -> m.getTenantId().equals(tenantId));
            if (!member) {
                throw new FixnaException("TENANT_MEMBERSHIP_REQUIRED", HttpStatus.FORBIDDEN,
                        "You do not belong to this tenant.");
            }
            userMemberships = userMemberships.stream()
                    .filter(m -> m.getTenantId().equals(tenantId))
                    .toList();
        }

        List<ProductDiscoveryDtos.EligibleTenant> eligible = new ArrayList<>();
        boolean anyMembership = !userMemberships.isEmpty();
        boolean anyEntitlementPresent = false;
        boolean anyEntitlementEffective = false;
        boolean anyMembershipInactive = false;

        for (CentralTenantMembership membership : userMemberships) {
            boolean membershipActive = CentralTenantMembership.STATUS_ACTIVE.equals(membership.getStatus());
            if (!membershipActive) {
                anyMembershipInactive = true;
            }
            var entitlement = entitlements.findByTenantIdAndProductId(membership.getTenantId(), product.getId());
            if (entitlement.isEmpty()) {
                continue;
            }
            anyEntitlementPresent = true;
            boolean effective = entitlement.get().isCurrentlyEffective(now);
            anyEntitlementEffective = anyEntitlementEffective || effective;
            if (!membershipActive || !effective) {
                continue;
            }
            Set<String> granted = access.rolesFor(membership.getId(), product.getId());
            String highest = CentralAccessService.highestRole(granted);
            if (highest == null || !meetsMinimum(granted)) {
                continue;
            }
            var tenant = tenants.findById(membership.getTenantId())
                    .filter(t -> CentralTenant.STATUS_ACTIVE.equals(t.getStatus()));
            if (tenant.isEmpty()) {
                continue;
            }
            CentralTenant t = tenant.get();
            eligible.add(new ProductDiscoveryDtos.EligibleTenant(
                    t.getId(), t.getTenantCode(), t.getTenantName(), highest,
                    List.copyOf(granted)));
        }

        if (!eligible.isEmpty()) {
            ProductDiscoveryDtos.EligibleTenant chosen = eligible.get(0);
            if (tenantId != null) {
                for (ProductDiscoveryDtos.EligibleTenant e : eligible) {
                    if (e.tenantId().equals(tenantId)) {
                        chosen = e;
                        break;
                    }
                }
            }
            return new ProductDiscoveryDtos.ProductAccessState(
                    product.getProductCode(), true, true, STATE_ACTIVE, true,
                    chosen.tenantId(), List.copyOf(eligible), chosen.permissions(),
                    null, ACTION_OPEN_WORKSPACE);
        }

        var open = requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, product.getId(), OPEN_REQUEST_STATUSES);
        if (!open.isEmpty()) {
            return denied(product, STATE_ACCESS_REQUESTED, ACTION_NONE, open.get(0).getId());
        }
        if (hasPendingInvitation(user, product, now)) {
            return denied(product, STATE_INVITATION_PENDING, ACTION_ACCEPT_INVITATION, null);
        }
        if (anyMembershipInactive) {
            return denied(product, STATE_MEMBERSHIP_INACTIVE, ACTION_REQUEST_ACCESS, null);
        }
        if (anyEntitlementPresent && !anyEntitlementEffective) {
            return denied(product, STATE_ENTITLEMENT_INACTIVE, ACTION_REQUEST_ACCESS, null);
        }
        if (anyMembership) {
            return denied(product, STATE_ONBOARDING_REQUIRED, ACTION_CREATE_TENANT, null);
        }
        return denied(product, STATE_DISCOVERY_ONLY, ACTION_REQUEST_ACCESS, null);
    }

    private ProductDiscoveryDtos.ProductAccessState denied(CentralProduct product, String state,
            String action, UUID pendingRequestId) {
        return new ProductDiscoveryDtos.ProductAccessState(
                product.getProductCode(), true, true, state, false,
                null, List.of(), List.of(), pendingRequestId, action);
    }

    private boolean hasPendingInvitation(User user, CentralProduct product, OffsetDateTime now) {
        if (user == null || user.getEmail() == null) {
            return false;
        }
        return invitations.findByInvitedEmailAndProductIdAndInvitationStatus(
                        user.getEmail(), product.getId(), CentralTenantInvitation.STATUS_PENDING)
                .stream()
                .anyMatch(i -> i.getExpiresAt() == null || i.getExpiresAt().isAfter(now));
    }

    private boolean meetsMinimum(Set<String> granted) {
        int minimumIndex = CentralAccessService.ROLE_PRECEDENCE.indexOf(MIN_ROLE);
        for (String role : granted) {
            int idx = CentralAccessService.ROLE_PRECEDENCE.indexOf(role);
            if (idx >= 0 && idx <= minimumIndex) {
                return true;
            }
        }
        return false;
    }
}

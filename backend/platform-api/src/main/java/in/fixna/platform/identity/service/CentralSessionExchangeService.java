package in.fixna.platform.identity.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.UserRepository;

/**
 * Central side of the approved session-exchange bridge (Phase C, audit §5.4
 * option (i)+(iii)): a validated central session ({@code FIXNA_SESSION})
 * proves the caller's central identity; this service resolves — server-side
 * only — the central tenant + product entitlement + highest product role the
 * caller is entitled to, so a product module can lazily link its local user
 * row and mint its existing tenant-scoped credential.
 *
 * <p>Fail-closed everywhere: no ACTIVE central membership with an effective
 * entitlement and at least a VIEWER role for the product means no exchange.
 * Client-supplied tenant hints are re-validated, never trusted.
 */
@Service
public class CentralSessionExchangeService {

    public record ExchangeContext(
            UUID centralUserId,
            String email,
            String displayName,
            UUID centralTenantId,
            String centralTenantName,
            String productCode,
            String highestRole) {}

    private final UserRepository users;
    private final CentralTenantMembershipRepository memberships;
    private final CentralAccessService access;

    public CentralSessionExchangeService(UserRepository users,
                                         CentralTenantMembershipRepository memberships,
                                         CentralAccessService access) {
        this.users = users;
        this.memberships = memberships;
        this.access = access;
    }

    /**
     * Resolves the exchange context for a centrally authenticated user.
     *
     * @param tenantIdHint optional client hint; when present it must be a
     *                     tenant the caller actively belongs to, otherwise
     *                     the exchange is denied (never silently substituted)
     */
    @Transactional(readOnly = true)
    public ExchangeContext resolve(UUID centralUserId, String productCode, UUID tenantIdHint) {
        User user = users.findById(centralUserId)
                .orElseThrow(() -> new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED,
                        "Authentication required"));
        CentralProduct product = access.requireProduct(productCode);

        List<CentralTenantMembership> active = memberships.findByUserIdAndStatus(
                centralUserId, CentralTenantMembership.STATUS_ACTIVE);

        Optional<CentralTenant> tenant = resolveTenant(active, product, tenantIdHint);
        if (tenant.isEmpty()) {
            throw new FixnaException("PRODUCT_ACCESS_REQUIRED", HttpStatus.FORBIDDEN,
                    "You do not have access to this product. Complete onboarding or request access first.");
        }
        CentralTenant resolved = tenant.get();
        // Re-validate the full three layers for the resolved tenant (defense in
        // depth: the hint branch above only proved ACTIVE membership).
        access.requireEntitlement(resolved.getId(), product.getId());
        CentralTenantMembership membership = access.requireMembership(resolved.getId(), centralUserId);
        var roles = access.rolesFor(membership.getId(), product.getId());
        String highest = CentralAccessService.highestRole(roles);
        if (highest == null) {
            throw new FixnaException("PRODUCT_ACCESS_REQUIRED", HttpStatus.FORBIDDEN,
                    "You do not have access to this product. Complete onboarding or request access first.");
        }
        return new ExchangeContext(centralUserId, user.getEmail(), user.getName(),
                resolved.getId(), resolved.getTenantName(), product.getProductCode(), highest);
    }

    private Optional<CentralTenant> resolveTenant(List<CentralTenantMembership> active,
                                                  CentralProduct product, UUID tenantIdHint) {
        if (tenantIdHint != null) {
            // Explicit hint: must be one of the caller's ACTIVE memberships and
            // must pass the full entitlement+role check — no substitution.
            boolean member = active.stream().anyMatch(m -> m.getTenantId().equals(tenantIdHint));
            if (!member) {
                return Optional.empty();
            }
            try {
                return Optional.of(access.requireTenant(tenantIdHint));
            } catch (FixnaException notActive) {
                return Optional.empty();
            }
        }
        for (CentralTenantMembership membership : active) {
            UUID tenantId = membership.getTenantId();
            if (access.hasProductAccess(membership.getUserId(), tenantId,
                    product.getProductCode(), "VIEWER")) {
                try {
                    return Optional.of(access.requireTenant(tenantId));
                } catch (FixnaException ignored) {
                    // Tenant suspended/disabled: try the next membership.
                }
            }
        }
        return Optional.empty();
    }
}

package in.fixna.platform.hospitality.tenant;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.tenant.MembershipRole;

/**
 * Request-scoped tenant/user identity for the hospitality module.
 *
 * <p>Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 2): populated
 * per-request by {@code CentralProductContextFilter} with CENTRAL
 * tenant/user ids and the entitlement-derived role — never from
 * client-supplied parameters and never from a hospitality-module JWT.
 * Every tenant-owned repository call must resolve scope from here. Always
 * cleared at the end of the request by the central product context filter.
 */
public final class TenantContext {

    private record Scope(UUID tenantId, UUID userId, MembershipRole role) {}

    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(UUID tenantId, UUID userId) {
        set(tenantId, userId, MembershipRole.TENANT_VIEWER);
    }

    public static void set(UUID tenantId, UUID userId, MembershipRole role) {
        if (tenantId == null || userId == null) {
            throw new FixnaException(
                    "TENANT_CONTEXT_INVALID",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tenant context requires both tenant and user identity");
        }
        CURRENT.set(new Scope(tenantId, userId, role == null ? MembershipRole.TENANT_VIEWER : role));
    }

    /** Returns the current tenant id or throws when no request scope exists. */
    public static UUID requireTenantId() {
        Scope scope = CURRENT.get();
        if (scope == null) {
            throw new FixnaException(
                    "TENANT_CONTEXT_MISSING",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tenant context is not available for this request");
        }
        return scope.tenantId();
    }

    /** Returns the current user id or throws when no request scope exists. */
    public static UUID requireUserId() {
        Scope scope = CURRENT.get();
        if (scope == null) {
            throw new FixnaException(
                    "TENANT_CONTEXT_MISSING",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tenant context is not available for this request");
        }
        return scope.userId();
    }

    public static void clear() {
        CURRENT.remove();
    }

    /** Current role or VIEWER when no scope exists (used for fail-closed checks). */
    public static MembershipRole currentRole() {
        Scope scope = CURRENT.get();
        return scope == null ? MembershipRole.TENANT_VIEWER : scope.role();
    }

    /** Throws FORBIDDEN unless the current role may mutate tenant resources. */
    public static void requireWrite() {
        if (!currentRole().canWrite()) {
            throw new FixnaException("FORBIDDEN", HttpStatus.FORBIDDEN, "Write access denied for this role");
        }
    }

    /** Throws FORBIDDEN unless the current role may manage memberships/settings. */
    public static void requireAdmin() {
        if (!currentRole().canAdminister()) {
            throw new FixnaException("FORBIDDEN", HttpStatus.FORBIDDEN, "Admin access required");
        }
    }
}
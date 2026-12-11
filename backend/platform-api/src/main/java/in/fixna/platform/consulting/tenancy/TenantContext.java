package in.fixna.platform.consulting.tenancy;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.consulting.rbac.Permission;
import in.fixna.platform.consulting.rbac.Role;
import in.fixna.platform.consulting.rbac.RolePermissions;

/**
 * Request-scoped tenant/user identity for the consulting module.
 *
 * <p>Fully-central staff auth (CENTRAL_AUTH_PROGRESS.md Chunk 6): populated
 * per-request by {@code CentralProductContextFilter} with CENTRAL
 * tenant/user ids and the entitlement-derived staff role — never from client
 * input. The client-portal flow (Chunk 7) still populates it (client scope)
 * from the portal token via {@code ConsultingPortalTokenAuthenticator}.
 * {@code clientId} is null for staff scope.
 */
public final class TenantContext {

    private record Scope(UUID tenantId, UUID userId, Role role, UUID clientId) {}

    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(UUID tenantId, UUID userId, Role role) {
        set(tenantId, userId, role, null);
    }

    public static void set(UUID tenantId, UUID userId, Role role, UUID clientId) {
        if (tenantId == null || userId == null) {
            throw new FixnaException(
                    "TENANT_CONTEXT_INVALID",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tenant context requires both tenant and user identity");
        }
        CURRENT.set(new Scope(tenantId, userId, role == null ? Role.CLIENT_USER : role, clientId));
    }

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

    public static Role currentRole() {
        Scope scope = CURRENT.get();
        return scope == null ? Role.CLIENT_USER : scope.role();
    }

    public static UUID clientIdOrNull() {
        Scope scope = CURRENT.get();
        return scope == null ? null : scope.clientId();
    }

    public static UUID requireClientId() {
        Scope scope = CURRENT.get();
        if (scope == null || scope.clientId() == null) {
            throw new FixnaException(
                    "CLIENT_SCOPE_MISSING",
                    HttpStatus.FORBIDDEN,
                    "Client portal scope is required for this request");
        }
        return scope.clientId();
    }

    public static boolean hasPermission(Permission permission) {
        return RolePermissions.has(currentRole(), permission);
    }

    public static void requirePermission(Permission permission) {
        if (!hasPermission(permission)) {
            throw new FixnaException("FORBIDDEN", HttpStatus.FORBIDDEN, "Permission denied: " + permission);
        }
    }

    public static void clear() {
        CURRENT.remove();
    }
}

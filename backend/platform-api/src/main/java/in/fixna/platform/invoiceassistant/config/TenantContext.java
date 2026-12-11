package in.fixna.platform.invoiceassistant.config;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.invoiceassistant.security.Permission;

/**
 * Request-scoped tenant/user identity for the invoiceassistant module.
 *
 * <p>Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 4): populated
 * per-request by {@code CentralProductContextFilter} with CENTRAL
 * tenant/user ids resolved from the central entitlement — never from
 * client-supplied parameters and never from an invoiceassistant-module JWT
 * (module auth was deleted in this chunk). Always cleared at the end of
 * the request by the central product context filter.
 */
public final class TenantContext {

    private record Scope(UUID tenantId, UUID userId) {}

    private static final ThreadLocal<Scope> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(UUID tenantId, UUID userId) {
        if (tenantId == null || userId == null) {
            throw new FixnaException(
                    "TENANT_CONTEXT_INVALID",
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tenant context requires both tenant and user identity");
        }
        CURRENT.set(new Scope(tenantId, userId));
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

    public static boolean hasPermission(Permission permission) {
        // Fully-central auth (Chunk 4): product access itself is enforced
        // BEFORE this context exists — CentralProductContextFilter resolves
        // the caller's ACTIVE central membership + effective INVOICE_ASSISTANT
        // entitlement and rejects (403 PRODUCT_ACCESS_REQUIRED) anyone
        // without it. Reaching a service therefore already proves
        // entitlement; there is no per-permission role mapping in the module
        // context today (the filter sets only tenant/user ids here).
        // Role-derived granularity (e.g. VIEWER read-only) is NOT enforced
        // by this stub — deferred to a dedicated central-permission-model
        // follow-up (see docs/api audit §7.2); not silently claimed here.
        return true;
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

package in.fixna.platform.localboost.admin;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.repository.CentralTenantRepository;

/**
 * Fail-closed platform-admin gate for LocalBoost admin surfaces
 * (fully-central auth, CENTRAL_AUTH_PROGRESS.md Chunk 5).
 *
 * <p>Replaces the legacy module {@code TenantType.INTERNAL} check, which has
 * no central equivalent: the caller's CENTRAL tenant — resolved server-side
 * by {@code CentralProductContextFilter}, never from client input — must have
 * a {@code tenant_code} listed in
 * {@code fixna.localboost.platform-admin-tenant-codes}. An empty allowlist
 * denies everyone. Tenant membership roles (even OWNER) never satisfy this
 * gate on their own.
 */
@Component
public class PlatformAdminGate {

    private final CentralTenantRepository tenants;
    private final Set<String> adminTenantCodes;

    public PlatformAdminGate(CentralTenantRepository tenants,
            @Value("${fixna.localboost.platform-admin-tenant-codes:}") String adminTenantCodes) {
        this.tenants = tenants;
        this.adminTenantCodes = adminTenantCodes == null ? Set.of()
                : Arrays.stream(adminTenantCodes.split(","))
                        .map(code -> code.trim().toLowerCase(Locale.ROOT))
                        .filter(code -> !code.isEmpty())
                        .collect(Collectors.toUnmodifiableSet());
    }

    /** Throws FORBIDDEN unless the caller's central tenant is allowlisted. */
    public void requirePlatformAdmin() {
        if (adminTenantCodes.isEmpty()) {
            throw forbidden();
        }
        CentralTenant tenant = tenants.findById(TenantContext.requireTenantId())
                .orElseThrow(PlatformAdminGate::forbidden);
        String code = tenant.getTenantCode() == null ? ""
                : tenant.getTenantCode().trim().toLowerCase(Locale.ROOT);
        if (!adminTenantCodes.contains(code)) {
            throw forbidden();
        }
    }

    static FixnaException forbidden() {
        return new FixnaException(
                "FORBIDDEN", HttpStatus.FORBIDDEN, "Platform admin access required");
    }
}

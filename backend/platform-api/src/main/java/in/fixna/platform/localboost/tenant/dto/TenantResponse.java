package in.fixna.platform.localboost.tenant.dto;

import java.util.UUID;

import in.fixna.platform.localboost.tenant.Tenant;
import in.fixna.platform.localboost.tenant.TenantType;

/** Tenant response DTO. Never exposes other tenants. */
public record TenantResponse(UUID id, String name, TenantType tenantType) {

    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(tenant.getId(), tenant.getName(), tenant.getTenantType());
    }
}

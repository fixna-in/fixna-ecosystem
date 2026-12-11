package in.fixna.platform.localboost.tenant.dto;

import java.util.UUID;

import in.fixna.platform.identity.model.CentralTenant;

/**
 * Tenant response DTO (fully-central auth, CENTRAL_AUTH_PROGRESS.md Chunk 5).
 * Backed by the central {@code platform.tenants} row — never exposes module
 * tenant rows or other tenants.
 */
public record TenantResponse(UUID id, String name, String tenantCode, String status) {

    public static TenantResponse from(CentralTenant tenant) {
        return new TenantResponse(
                tenant.getId(), tenant.getTenantName(), tenant.getTenantCode(), tenant.getStatus());
    }
}

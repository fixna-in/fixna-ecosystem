package in.fixna.platform.localboost.common.audit;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.localboost.admin.PlatformAdminGate;
import in.fixna.platform.tenant.MembershipRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * WF09 audit viewer (fully-central, Chunk 5): regular tenants only see their
 * own rows; allowlisted platform-admin tenants may inspect any tenant after
 * the gate; action filter and metadata JSON mapping are correct.
 */
@ExtendWith(MockitoExtension.class)
class AuditViewerServiceTest {

    @Mock AuditLogRepository logs;
    @Mock CentralTenantRepository tenants;

    private AuditViewerService service;
    private final UUID tenantA = UUID.randomUUID();
    private final UUID tenantB = UUID.randomUUID();
    private final UUID adminTenant = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        PlatformAdminGate gate = new PlatformAdminGate(tenants, "fixna-admin");
        service = new AuditViewerService(logs, gate);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private AuditLog log(UUID tenantId) {
        AuditLog row = new AuditLog();
        row.setId(UUID.randomUUID());
        row.setTenantId(tenantId);
        row.setAction("campaign.created");
        return row;
    }

    private CentralTenant centralTenant(UUID id, String code) {
        return CentralTenant.builder().id(id).tenantCode(code).tenantName("T")
                .status(CentralTenant.STATUS_ACTIVE).build();
    }

    @Test
    void currentTenantReadsOnlyOwnRows() {
        TenantContext.set(tenantA, userId, MembershipRole.TENANT_OWNER);
        AuditLog owned = log(tenantA);
        when(logs.findByTenantId(eq(tenantA), any(Pageable.class)))
                .thenReturn(new PageImpl<>(java.util.List.of(owned)));

        Page<AuditLog> result = service.listForCurrentTenant(null, 0, 20);

        assertThat(result.getContent()).extracting(AuditLog::getTenantId).containsOnly(tenantA);
        verify(logs).findByTenantId(eq(tenantA), any(Pageable.class));
    }

    @Test
    void actionFilterPassesThrough() {
        TenantContext.set(tenantA, userId, MembershipRole.TENANT_OWNER);
        when(logs.findByTenantIdAndAction(eq(tenantA), eq("lead.created"), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.listForCurrentTenant("lead.created", 0, 20);

        verify(logs).findByTenantIdAndAction(eq(tenantA), eq("lead.created"), any(Pageable.class));
    }

    @Test
    void nonAdminTenantForbiddenFromAdminView() {
        TenantContext.set(tenantB, userId, MembershipRole.TENANT_OWNER);
        when(tenants.findById(tenantB)).thenReturn(Optional.of(centralTenant(tenantB, "demo-smb")));

        assertThatThrownBy(() -> service.listForTenant(tenantA, null, 0, 20))
                .isInstanceOf(FixnaException.class)
                .extracting(ex -> ((FixnaException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminTenantAllowedToAdminView() {
        TenantContext.set(adminTenant, userId, MembershipRole.TENANT_OWNER);
        when(tenants.findById(adminTenant))
                .thenReturn(Optional.of(centralTenant(adminTenant, "fixna-admin")));
        when(logs.findByTenantId(eq(tenantA), any(Pageable.class)))
                .thenReturn(new PageImpl<>(java.util.List.of(log(tenantA))));

        Page<AuditLog> result = service.listForTenant(tenantA, null, 0, 20);

        assertThat(result.getContent()).hasSize(1);
        verify(logs).findByTenantId(eq(tenantA), any(Pageable.class));
    }

    @Test
    void metadataJsonEscapesQuotesAndBackslashes() {
        String json = AuditViewerService.metadataJson(
                Map.of("note", "a \"quoted\" \\ value", "id", "7"));
        assertThat(json)
                .contains("\"note\":\"a \\\"quoted\\\" \\\\ value\"")
                .contains("\"id\":\"7\"");
    }
}

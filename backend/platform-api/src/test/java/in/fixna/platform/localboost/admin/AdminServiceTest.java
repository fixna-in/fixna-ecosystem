package in.fixna.platform.localboost.admin;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import in.fixna.platform.billing.PlanCode;
import in.fixna.platform.billing.Subscription;
import in.fixna.platform.billing.SubscriptionService;
import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.tenant.MembershipRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Fully-central admin gate (Chunk 5): allowlisted central tenant code only. */
@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock CentralTenantRepository tenants;
    @Mock CentralTenantMembershipRepository memberships;
    @Mock UserRepository users;
    @Mock CentralAccessService access;
    @Mock SubscriptionService subscriptions;

    private final UUID adminTenantId = UUID.randomUUID();
    private final UUID targetTenantId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    private AdminService service() {
        PlatformAdminGate gate = new PlatformAdminGate(tenants, "fixna-admin");
        return new AdminService(tenants, memberships, users, access, gate, subscriptions);
    }

    @AfterEach
    void clear() {
        TenantContext.clear();
    }

    private CentralTenant centralTenant(UUID id, String code) {
        return CentralTenant.builder().id(id).tenantCode(code).tenantName("T")
                .status(CentralTenant.STATUS_ACTIVE).build();
    }

    @Test
    void parsePlanCodeRejectsUnknownValues() {
        assertThatThrownBy(() -> AdminService.parsePlanCode("enterprise"))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> {
                    FixnaException failure = (FixnaException) ex;
                    assertThat(failure.getCode()).isEqualTo("INVALID_PLAN_CODE");
                    assertThat(failure.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });
    }

    @Test
    void updatePlanAllowedForAllowlistedTenantCode() {
        TenantContext.set(adminTenantId, userId, MembershipRole.TENANT_OWNER);
        when(tenants.findById(adminTenantId))
                .thenReturn(Optional.of(centralTenant(adminTenantId, "fixna-admin")));
        Subscription updated = new Subscription();
        updated.setTenantId(targetTenantId);
        updated.setPlanCode(PlanCode.GROWTH.name());
        updated.setStatus("ACTIVE");
        when(subscriptions.updatePlan(eq(targetTenantId), eq(PlanCode.GROWTH))).thenReturn(updated);

        Subscription result = service().updatePlan(targetTenantId, "growth");

        assertThat(result.getPlanCode()).isEqualTo("GROWTH");
        verify(subscriptions).updatePlan(targetTenantId, PlanCode.GROWTH);
    }

    @Test
    void nonAllowlistedTenantCannotUpdatePlans() {
        UUID smbTenant = UUID.randomUUID();
        TenantContext.set(smbTenant, userId, MembershipRole.TENANT_OWNER);
        when(tenants.findById(smbTenant))
                .thenReturn(Optional.of(centralTenant(smbTenant, "demo-smb")));

        assertThatThrownBy(() -> service().updatePlan(targetTenantId, "STARTER"))
                .isInstanceOf(FixnaException.class)
                .extracting(ex -> ((FixnaException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void emptyAllowlistDeniesEveryone() {
        TenantContext.set(adminTenantId, userId, MembershipRole.TENANT_OWNER);
        PlatformAdminGate gate = new PlatformAdminGate(tenants, "");
        AdminService service = new AdminService(tenants, memberships, users, access, gate, subscriptions);

        assertThatThrownBy(() -> service.updatePlan(targetTenantId, "STARTER"))
                .isInstanceOf(FixnaException.class)
                .extracting(ex -> ((FixnaException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}

package in.fixna.platform.localboost.tenant;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.localboost.common.audit.AuditPublisher;
import in.fixna.platform.localboost.tenant.dto.MembershipResponse;
import in.fixna.platform.localboost.tenant.dto.TenantResponse;
import in.fixna.platform.tenant.MembershipRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Fully-central tenant service (Chunk 5): central registry only, scope from context. */
@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock CentralTenantRepository tenants;
    @Mock CentralTenantMembershipRepository memberships;
    @Mock UserRepository users;
    @Mock CentralAccessService access;
    @Mock in.fixna.platform.identity.service.TenantService onboarding;
    @Mock AuditPublisher audit;

    @InjectMocks TenantService service;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID actorId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final CentralProduct product = CentralProduct.builder()
            .id(UUID.randomUUID()).productCode("LOCALBOOST").status("ACTIVE").build();

    @AfterEach
    void clear() {
        TenantContext.clear();
    }

    private CentralTenantMembership membership(UUID id, UUID userId, String status) {
        return CentralTenantMembership.builder()
                .id(id).tenantId(tenantId).userId(userId).status(status).build();
    }

    @Test
    void currentReturnsCentralTenant() {
        TenantContext.set(tenantId, actorId, MembershipRole.TENANT_OWNER);
        when(tenants.findById(tenantId)).thenReturn(Optional.of(CentralTenant.builder()
                .id(tenantId).tenantCode("acme-123").tenantName("Acme")
                .status(CentralTenant.STATUS_ACTIVE).build()));

        TenantResponse body = service.current();

        assertThat(body.id()).isEqualTo(tenantId);
        assertThat(body.name()).isEqualTo("Acme");
        assertThat(body.tenantCode()).isEqualTo("acme-123");
        assertThat(body.status()).isEqualTo("ACTIVE");
    }

    @Test
    void createDelegatesToCentralOnboarding() {
        TenantContext.set(tenantId, actorId, MembershipRole.TENANT_OWNER);
        CentralTenant created = CentralTenant.builder()
                .id(UUID.randomUUID()).tenantCode("newco-9").tenantName("New Co")
                .status(CentralTenant.STATUS_ACTIVE).build();
        when(onboarding.createTenant(eq(actorId), eq("New Co"), eq("LOCALBOOST")))
                .thenReturn(new in.fixna.platform.identity.service.TenantService.OnboardingResult(
                        created, null, false));

        TenantResponse body = service.create("  New Co  ");

        assertThat(body.name()).isEqualTo("New Co");
        verify(audit).publish(any());
    }

    @Test
    void membersListsActiveWithCentralRolesAndEmails() {
        TenantContext.set(tenantId, actorId, MembershipRole.TENANT_ADMIN);
        CentralTenantMembership owner = membership(UUID.randomUUID(), actorId,
                CentralTenantMembership.STATUS_ACTIVE);
        CentralTenantMembership member = membership(UUID.randomUUID(), memberId,
                CentralTenantMembership.STATUS_ACTIVE);
        CentralTenantMembership revoked = membership(UUID.randomUUID(), UUID.randomUUID(),
                CentralTenantMembership.STATUS_REVOKED);
        when(memberships.findByTenantId(tenantId)).thenReturn(List.of(owner, member, revoked));
        when(access.requireProduct("LOCALBOOST")).thenReturn(product);
        when(access.rolesFor(owner.getId(), product.getId()))
                .thenReturn(Set.of(CentralTenantMembershipRole.ROLE_OWNER));
        when(access.rolesFor(member.getId(), product.getId()))
                .thenReturn(Set.of(CentralTenantMembershipRole.ROLE_MEMBER));
        when(users.findById(actorId)).thenReturn(Optional.of(
                User.builder().id(actorId).email("actor@example.com").name("Actor").build()));
        when(users.findById(memberId)).thenReturn(Optional.of(
                User.builder().id(memberId).email("member@example.com").name("Member").build()));

        List<MembershipResponse> body = service.members();

        assertThat(body).hasSize(2);
        assertThat(body).extracting(MembershipResponse::email)
                .containsExactly("actor@example.com", "member@example.com");
        assertThat(body).extracting(MembershipResponse::role)
                .containsExactly("OWNER", "MEMBER");
    }

    @Test
    void removeMemberRevokesViaCentralOnboarding() {
        TenantContext.set(tenantId, actorId, MembershipRole.TENANT_ADMIN);
        CentralTenantMembership member = membership(UUID.randomUUID(), memberId,
                CentralTenantMembership.STATUS_ACTIVE);
        when(memberships.findByTenantIdAndUserId(tenantId, memberId))
                .thenReturn(Optional.of(member));
        when(access.requireProduct("LOCALBOOST")).thenReturn(product);
        when(access.rolesFor(member.getId(), product.getId()))
                .thenReturn(Set.of(CentralTenantMembershipRole.ROLE_MEMBER));

        service.removeMember(memberId);

        verify(onboarding).revokeMembership(tenantId, memberId, actorId);
        verify(audit).publish(any());
    }

    @Test
    void removeMemberProtectsLastOwner() {
        TenantContext.set(tenantId, actorId, MembershipRole.TENANT_OWNER);
        CentralTenantMembership owner = membership(UUID.randomUUID(), memberId,
                CentralTenantMembership.STATUS_ACTIVE);
        when(memberships.findByTenantIdAndUserId(tenantId, memberId))
                .thenReturn(Optional.of(owner));
        when(access.requireProduct("LOCALBOOST")).thenReturn(product);
        when(access.rolesFor(owner.getId(), product.getId()))
                .thenReturn(Set.of(CentralTenantMembershipRole.ROLE_OWNER));
        when(memberships.findByTenantId(tenantId)).thenReturn(List.of(owner));

        assertThatThrownBy(() -> service.removeMember(memberId))
                .isInstanceOf(FixnaException.class)
                .extracting(ex -> ((FixnaException) ex).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        verify(onboarding, never()).revokeMembership(any(), any(), any());
    }
}

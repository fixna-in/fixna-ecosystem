package in.fixna.platform.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantInvitation;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.model.CentralTenantProductEntitlement;
import in.fixna.platform.identity.model.ProductAccessRequest;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralProductRepository;
import in.fixna.platform.identity.repository.CentralTenantInvitationRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository;
import in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.ProductAccessRequestRepository;

/**
 * Access-state computation: every state in the discovery model, tenant
 * scoping, and the priority order (ACTIVE &gt; request &gt; invitation &gt;
 * inactive &gt; onboarding &gt; discovery-only).
 */
class ProductAccessServiceTest {

    private CentralTenantMembershipRepository memberships;
    private CentralTenantProductEntitlementRepository entitlements;
    private CentralTenantMembershipRoleRepository roles;
    private CentralTenantRepository tenants;
    private CentralTenantInvitationRepository invitations;
    private ProductAccessRequestRepository requests;
    private ProductAccessService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();
    private final User user = User.builder().id(userId).email("user@example.test").build();

    @BeforeEach
    void setUp() {
        var products = mock(CentralProductRepository.class);
        memberships = mock(CentralTenantMembershipRepository.class);
        entitlements = mock(CentralTenantProductEntitlementRepository.class);
        roles = mock(CentralTenantMembershipRoleRepository.class);
        tenants = mock(CentralTenantRepository.class);
        invitations = mock(CentralTenantInvitationRepository.class);
        requests = mock(ProductAccessRequestRepository.class);
        var access = new CentralAccessService(tenants, products, memberships, entitlements, roles);
        service = new ProductAccessService(access, memberships, entitlements, tenants, invitations, requests);

        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").status("ACTIVE").build()));
        when(memberships.findByUserId(userId)).thenReturn(List.of());
        when(requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, productId, List.of("SUBMITTED", "UNDER_REVIEW"))).thenReturn(List.of());
        when(invitations.findByInvitedEmailAndProductIdAndInvitationStatus(
                "user@example.test", productId, "PENDING")).thenReturn(List.of());
    }

    private CentralTenantMembership membership(String status) {
        return CentralTenantMembership.builder().id(membershipId).tenantId(tenantId)
                .userId(userId).status(status).build();
    }

    private void stubActive(String role) {
        when(memberships.findByUserId(userId)).thenReturn(List.of(membership("ACTIVE")));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.of(
                CentralTenantProductEntitlement.builder().tenantId(tenantId).productId(productId)
                        .entitlementStatus("ACTIVE").effectiveFrom(OffsetDateTime.now().minusDays(1)).build()));
        when(roles.findByMembershipIdAndProductId(membershipId, productId)).thenReturn(
                List.of(CentralTenantMembershipRole.builder().membershipId(membershipId)
                        .productId(productId).roleCode(role).build()));
        when(tenants.findById(tenantId)).thenReturn(Optional.of(CentralTenant.builder()
                .id(tenantId).tenantCode("acme").tenantName("Acme").status("ACTIVE").build()));
    }

    @Test
    void activeWhenMembershipEntitlementAndRolePass() {
        stubActive("MANAGER");
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("ACTIVE");
        assertThat(state.operationalAccess()).isTrue();
        assertThat(state.requiredAction()).isEqualTo("OPEN_WORKSPACE");
        assertThat(state.selectedTenantId()).isEqualTo(tenantId);
        assertThat(state.permissions()).containsExactly("MANAGER");
        assertThat(state.eligibleTenants()).hasSize(1);
    }

    @Test
    void discoveryOnlyForAuthenticatedUserWithoutMemberships() {
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("DISCOVERY_ONLY");
        assertThat(state.operationalAccess()).isFalse();
        assertThat(state.requiredAction()).isEqualTo("REQUEST_ACCESS");
        assertThat(state.permissions()).isEmpty();
    }

    @Test
    void onboardingRequiredWhenMemberButNoEntitlement() {
        when(memberships.findByUserId(userId)).thenReturn(List.of(membership("ACTIVE")));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.empty());
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("ONBOARDING_REQUIRED");
        assertThat(state.requiredAction()).isEqualTo("CREATE_TENANT");
    }

    @Test
    void entitlementInactiveWhenEntitlementExpired() {
        when(memberships.findByUserId(userId)).thenReturn(List.of(membership("ACTIVE")));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.of(
                CentralTenantProductEntitlement.builder().tenantId(tenantId).productId(productId)
                        .entitlementStatus("ACTIVE")
                        .effectiveFrom(OffsetDateTime.now().minusDays(10))
                        .effectiveUntil(OffsetDateTime.now().minusDays(1)).build()));
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("ENTITLEMENT_INACTIVE");
    }

    @Test
    void membershipInactiveWhenRevoked() {
        when(memberships.findByUserId(userId)).thenReturn(List.of(membership("REVOKED")));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.of(
                CentralTenantProductEntitlement.builder().tenantId(tenantId).productId(productId)
                        .entitlementStatus("ACTIVE").effectiveFrom(OffsetDateTime.now().minusDays(1)).build()));
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("MEMBERSHIP_INACTIVE");
    }


    @Test
    void accessRequestedWhenOpenRequestExists() {
        UUID requestId = UUID.randomUUID();
        when(requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, productId, List.of("SUBMITTED", "UNDER_REVIEW")))
                .thenReturn(List.of(ProductAccessRequest.builder().id(requestId)
                        .userId(userId).productId(productId).status("SUBMITTED").build()));
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("ACCESS_REQUESTED");
        assertThat(state.pendingRequestId()).isEqualTo(requestId);
        assertThat(state.requiredAction()).isEqualTo("NONE");
    }

    @Test
    void invitationPendingWhenInvitationExists() {
        when(invitations.findByInvitedEmailAndProductIdAndInvitationStatus(
                "user@example.test", productId, "PENDING"))
                .thenReturn(List.of(CentralTenantInvitation.builder()
                        .invitedEmail("user@example.test").productId(productId)
                        .invitationStatus("PENDING").expiresAt(OffsetDateTime.now().plusDays(1)).build()));
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("INVITATION_PENDING");
        assertThat(state.requiredAction()).isEqualTo("ACCEPT_INVITATION");
    }

    @Test
    void expiredInvitationIsIgnored() {
        when(invitations.findByInvitedEmailAndProductIdAndInvitationStatus(
                "user@example.test", productId, "PENDING"))
                .thenReturn(List.of(CentralTenantInvitation.builder()
                        .invitedEmail("user@example.test").productId(productId)
                        .invitationStatus("PENDING").expiresAt(OffsetDateTime.now().minusDays(1)).build()));
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("DISCOVERY_ONLY");
    }

    @Test
    void activeBeatsOpenRequest() {
        stubActive("VIEWER");
        when(requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, productId, List.of("SUBMITTED", "UNDER_REVIEW")))
                .thenReturn(List.of(ProductAccessRequest.builder().id(UUID.randomUUID())
                        .userId(userId).productId(productId).status("SUBMITTED").build()));
        var state = service.accessFor(userId, user, "LOCALBOOST", null);
        assertThat(state.accessState()).isEqualTo("ACTIVE");
    }

    @Test
    void tenantScopedProbeRejectsNonMember() {
        UUID otherTenant = UUID.randomUUID();
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> service.accessFor(userId, user, "LOCALBOOST", otherTenant))
                .isInstanceOf(in.fixna.platform.common.web.FixnaException.class)
                .satisfies(ex -> org.assertj.core.api.Assertions.assertThat(
                        ((in.fixna.platform.common.web.FixnaException) ex).getCode())
                        .isEqualTo("TENANT_MEMBERSHIP_REQUIRED"));
    }
}

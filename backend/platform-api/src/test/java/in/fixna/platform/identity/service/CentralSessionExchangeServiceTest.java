package in.fixna.platform.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.model.CentralTenantProductEntitlement;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralProductRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository;
import in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;
import in.fixna.platform.identity.repository.UserRepository;

/**
 * Session-exchange resolution (Phase C bridge): fail-closed entitlement +
 * role resolution for a centrally authenticated caller. No case may mint a
 * context without membership + effective entitlement + a product role.
 */
class CentralSessionExchangeServiceTest {

    private UserRepository users;
    private CentralTenantMembershipRepository memberships;
    private CentralTenantProductEntitlementRepository entitlements;
    private CentralTenantMembershipRoleRepository roles;
    private CentralSessionExchangeService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        memberships = mock(CentralTenantMembershipRepository.class);
        entitlements = mock(CentralTenantProductEntitlementRepository.class);
        roles = mock(CentralTenantMembershipRoleRepository.class);
        CentralTenantRepository tenants = mock(CentralTenantRepository.class);
        CentralProductRepository products = mock(CentralProductRepository.class);
        var access = new CentralAccessService(tenants, products, memberships, entitlements, roles);
        service = new CentralSessionExchangeService(users, memberships, access);

        when(users.findById(userId)).thenReturn(Optional.of(User.builder()
                .id(userId).name("Asha Rao").email("asha@fixna.in").build()));
        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").productName("LocalBoost").status("ACTIVE").build()));
        when(tenants.findById(tenantId)).thenReturn(Optional.of(CentralTenant.builder()
                .id(tenantId).tenantCode("acme").tenantName("Acme Studio").status("ACTIVE").build()));
    }

    private void stubEntitled(String roleCode) {
        var membership = CentralTenantMembership.builder().id(membershipId).tenantId(tenantId)
                .userId(userId).status(CentralTenantMembership.STATUS_ACTIVE).build();
        when(memberships.findByUserIdAndStatus(userId, CentralTenantMembership.STATUS_ACTIVE))
                .thenReturn(List.of(membership));
        when(memberships.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.of(membership));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.of(
                CentralTenantProductEntitlement.builder().tenantId(tenantId).productId(productId)
                        .entitlementStatus(CentralTenantProductEntitlement.STATUS_ACTIVE)
                        .effectiveFrom(OffsetDateTime.now().minusDays(1)).build()));
        when(roles.findByMembershipIdAndProductId(membershipId, productId)).thenReturn(
                List.of(CentralTenantMembershipRole.builder().membershipId(membershipId)
                        .productId(productId).roleCode(roleCode).build()));
    }

    @Test
    void resolvesContextWhenEntitled() {
        stubEntitled("ADMIN");
        var ctx = service.resolve(userId, "LOCALBOOST", null);
        assertThat(ctx.email()).isEqualTo("asha@fixna.in");
        assertThat(ctx.centralTenantName()).isEqualTo("Acme Studio");
        assertThat(ctx.highestRole()).isEqualTo("ADMIN");
        assertThat(ctx.productCode()).isEqualTo("LOCALBOOST");
    }

    @Test
    void explicitHintResolvesWhenMember() {
        stubEntitled("MANAGER");
        var ctx = service.resolve(userId, "LOCALBOOST", tenantId);
        assertThat(ctx.centralTenantId()).isEqualTo(tenantId);
        assertThat(ctx.highestRole()).isEqualTo("MANAGER");
    }

    @Test
    void deniesWhenNoMembership() {
        when(memberships.findByUserIdAndStatus(userId, CentralTenantMembership.STATUS_ACTIVE))
                .thenReturn(List.of());
        assertThatThrownBy(() -> service.resolve(userId, "LOCALBOOST", null))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> {
                    assertThat(((FixnaException) ex).getCode()).isEqualTo("PRODUCT_ACCESS_REQUIRED");
                    assertThat(((FixnaException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                });
    }

    @Test
    void deniesForeignTenantHintWithoutSubstitution() {
        stubEntitled("OWNER");
        UUID foreignTenant = UUID.randomUUID();
        assertThatThrownBy(() -> service.resolve(userId, "LOCALBOOST", foreignTenant))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode())
                        .isEqualTo("PRODUCT_ACCESS_REQUIRED"));
    }

    @Test
    void deniesWithoutEntitlement() {
        var membership = CentralTenantMembership.builder().id(membershipId).tenantId(tenantId)
                .userId(userId).status(CentralTenantMembership.STATUS_ACTIVE).build();
        when(memberships.findByUserIdAndStatus(userId, CentralTenantMembership.STATUS_ACTIVE))
                .thenReturn(List.of(membership));
        when(memberships.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.of(membership));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.resolve(userId, "LOCALBOOST", tenantId))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode())
                        .isEqualTo("PRODUCT_NOT_ENTITLED"));
    }

    @Test
    void deniesUnknownCentralUser() {
        when(users.findById(userId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.resolve(userId, "LOCALBOOST", null))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode()).isEqualTo("UNAUTHORIZED"));
    }
}

package in.fixna.platform.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.model.CentralTenantProductEntitlement;
import in.fixna.platform.identity.repository.CentralProductRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository;
import in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository;
import in.fixna.platform.identity.repository.CentralTenantRepository;

/**
 * Three-layer authorization: membership + entitlement + product role.
 * Every denial is fail-closed with a stable machine-readable code.
 */
class CentralAccessServiceTest {

    private CentralProductRepository products;
    private CentralTenantMembershipRepository memberships;
    private CentralTenantProductEntitlementRepository entitlements;
    private CentralTenantMembershipRoleRepository roles;
    private CentralAccessService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        products = mock(CentralProductRepository.class);
        memberships = mock(CentralTenantMembershipRepository.class);
        entitlements = mock(CentralTenantProductEntitlementRepository.class);
        roles = mock(CentralTenantMembershipRoleRepository.class);
        service = new CentralAccessService(mock(CentralTenantRepository.class),
                products, memberships, entitlements, roles);
    }

    private void stubHappyPath(String roleCode) {
        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").productName("LocalBoost").status("ACTIVE").build()));
        when(memberships.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.of(
                CentralTenantMembership.builder().id(membershipId).tenantId(tenantId).userId(userId)
                        .status(CentralTenantMembership.STATUS_ACTIVE).build()));
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.of(
                CentralTenantProductEntitlement.builder().tenantId(tenantId).productId(productId)
                        .entitlementStatus(CentralTenantProductEntitlement.STATUS_ACTIVE)
                        .effectiveFrom(OffsetDateTime.now().minusDays(1)).build()));
        when(roles.findByMembershipIdAndProductId(membershipId, productId)).thenReturn(
                List.of(CentralTenantMembershipRole.builder().membershipId(membershipId)
                        .productId(productId).roleCode(roleCode).build()));
    }

    @Test
    void fullAccessWhenAllThreeLayersPass() {
        stubHappyPath("MANAGER");
        assertThat(service.hasProductAccess(userId, tenantId, "LOCALBOOST", "MEMBER")).isTrue();
    }

    @Test
    void deniesWithoutMembership() {
        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").status("ACTIVE").build()));
        when(memberships.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.empty());
        assertThat(service.hasProductAccess(userId, tenantId, "LOCALBOOST", "VIEWER")).isFalse();
        assertThatThrownBy(() -> service.requireMembership(tenantId, userId))
                .isInstanceOf(FixnaException.class)
                .hasMessageContaining("do not belong");
    }

    @Test
    void deniesRevokedMembership() {
        when(memberships.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.of(
                CentralTenantMembership.builder().id(membershipId).tenantId(tenantId).userId(userId)
                        .status(CentralTenantMembership.STATUS_REVOKED).build()));
        assertThatThrownBy(() -> service.requireMembership(tenantId, userId))
                .isInstanceOf(FixnaException.class);
    }

    @Test
    void deniesWithoutEntitlement() {
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.requireEntitlement(tenantId, productId))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode()).isEqualTo("PRODUCT_NOT_ENTITLED"));
    }

    @Test
    void deniesExpiredEntitlement() {
        when(entitlements.findByTenantIdAndProductId(tenantId, productId)).thenReturn(Optional.of(
                CentralTenantProductEntitlement.builder().tenantId(tenantId).productId(productId)
                        .entitlementStatus(CentralTenantProductEntitlement.STATUS_ACTIVE)
                        .effectiveFrom(OffsetDateTime.now().minusDays(10))
                        .effectiveUntil(OffsetDateTime.now().minusDays(1)).build()));
        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").status("ACTIVE").build()));
        when(memberships.findByTenantIdAndUserId(tenantId, userId)).thenReturn(Optional.of(
                CentralTenantMembership.builder().id(membershipId).tenantId(tenantId).userId(userId)
                        .status(CentralTenantMembership.STATUS_ACTIVE).build()));
        assertThat(service.hasProductAccess(userId, tenantId, "LOCALBOOST", "VIEWER")).isFalse();
    }

    @Test
    void deniesInsufficientRole() {
        stubHappyPath("VIEWER");
        assertThat(service.hasProductAccess(userId, tenantId, "LOCALBOOST", "ADMIN")).isFalse();
        assertThatThrownBy(() -> service.requireRole(membershipId, productId, "ADMIN"))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode()).isEqualTo("INSUFFICIENT_ROLE"));
    }

    @Test
    void rolePrecedenceHighestWins() {
        assertThat(CentralAccessService.highestRole(Set.of("VIEWER", "ADMIN", "MEMBER"))).isEqualTo("ADMIN");
        assertThat(CentralAccessService.highestRole(Set.of("OWNER", "ADMIN"))).isEqualTo("OWNER");
        assertThat(CentralAccessService.highestRole(Set.of())).isNull();
    }
}

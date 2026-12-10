package in.fixna.platform.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.dto.ProductDiscoveryDtos;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.ProductAccessRequest;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.ProductAccessRequestRepository;

/**
 * Request Assistance submissions: session-derived identity, registry/type
 * validation, own-membership tenant scoping, de-duplication, owner-only
 * reads, and the per-user rate limit.
 */
class ProductAccessRequestServiceTest {

    private ProductAccessRequestRepository requests;
    private CentralTenantMembershipRepository memberships;
    private ProductAccessRequestService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final User user = User.builder().id(userId).email("owner@example.test").name("Owner").build();

    @BeforeEach
    void setUp() {
        var products = mock(in.fixna.platform.identity.repository.CentralProductRepository.class);
        requests = mock(ProductAccessRequestRepository.class);
        memberships = mock(CentralTenantMembershipRepository.class);
        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").status("ACTIVE").build()));
        when(products.findById(productId)).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").status("ACTIVE").build()));
        when(requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, productId, List.of("SUBMITTED", "UNDER_REVIEW"))).thenReturn(List.of());
        when(requests.save(any())).thenAnswer(inv -> {
            var r = (ProductAccessRequest) inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });
        var access = new CentralAccessService(
                mock(in.fixna.platform.identity.repository.CentralTenantRepository.class),
                products, memberships,
                mock(in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository.class),
                mock(in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository.class));
        service = new ProductAccessRequestService(access, memberships, requests,
                mock(SecurityAuditService.class), 5);
    }

    private ProductDiscoveryDtos.CreateAccessRequest validRequest() {
        var req = new ProductDiscoveryDtos.CreateAccessRequest();
        req.setProductCode("LOCALBOOST");
        req.setRequestType("PRODUCT_ACCESS");
        req.setContactName("Owner");
        req.setContactEmail("spoofed@evil.test");
        req.setMessage("We would like onboarding.");
        req.setConsent(true);
        return req;
    }

    @Test
    void submitUsesSessionEmailNotClientSupplied() {
        var response = service.submit(userId, user, validRequest());
        assertThat(response.status()).isEqualTo("SUBMITTED");
        assertThat(response.productCode()).isEqualTo("LOCALBOOST");
        var captor = ArgumentCaptor.forClass(ProductAccessRequest.class);
        org.mockito.Mockito.verify(requests).save(captor.capture());
        assertThat(captor.getValue().getContactEmail()).isEqualTo("owner@example.test");
        assertThat(captor.getValue().getUserId()).isEqualTo(userId);
    }

    @Test
    void duplicateOpenRequestRejected() {
        when(requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, productId, List.of("SUBMITTED", "UNDER_REVIEW")))
                .thenReturn(List.of(ProductAccessRequest.builder().id(UUID.randomUUID())
                        .userId(userId).productId(productId).status("SUBMITTED").build()));
        assertThatThrownBy(() -> service.submit(userId, user, validRequest()))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode())
                        .isEqualTo("ACCESS_REQUEST_ALREADY_SUBMITTED"));
    }

    @Test
    void unknownRequestTypeRejected() {
        var req = validRequest();
        req.setRequestType("FREE_STUFF");
        assertThatThrownBy(() -> service.submit(userId, user, req))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode())
                        .isEqualTo("INVALID_REQUEST_TYPE"));
    }

    @Test
    void foreignTenantRejected() {
        var req = validRequest();
        req.setTenantId(UUID.randomUUID().toString());
        assertThatThrownBy(() -> service.submit(userId, user, req))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode())
                        .isEqualTo("TENANT_MEMBERSHIP_REQUIRED"));
    }

    @Test
    void ownerCanReadOwnRequestOthersCannot() {
        UUID requestId = UUID.randomUUID();
        when(requests.findById(requestId)).thenReturn(Optional.of(ProductAccessRequest.builder()
                .id(requestId).userId(userId).productId(productId).status("SUBMITTED").build()));
        assertThat(service.getOwn(userId, requestId).status()).isEqualTo("SUBMITTED");
        assertThatThrownBy(() -> service.getOwn(UUID.randomUUID(), requestId))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode())
                        .isEqualTo("ACCESS_REQUEST_NOT_FOUND"));
    }

    @Test
    void rateLimitEngagesAfterQuota() {
        var products = mock(in.fixna.platform.identity.repository.CentralProductRepository.class);
        when(products.findByProductCode("LOCALBOOST")).thenReturn(Optional.of(CentralProduct.builder()
                .id(productId).productCode("LOCALBOOST").status("ACTIVE").build()));
        var realAccess = new CentralAccessService(
                mock(in.fixna.platform.identity.repository.CentralTenantRepository.class),
                products, memberships,
                mock(in.fixna.platform.identity.repository.CentralTenantProductEntitlementRepository.class),
                mock(in.fixna.platform.identity.repository.CentralTenantMembershipRoleRepository.class));
        var limited = new ProductAccessRequestService(realAccess, memberships, requests,
                mock(SecurityAuditService.class), 1);
        limited.submit(userId, user, validRequest());
        assertThatThrownBy(() -> limited.submit(userId, user, validRequest()))
                .isInstanceOf(FixnaException.class)
                .satisfies(ex -> assertThat(((FixnaException) ex).getCode()).isEqualTo("RATE_LIMITED"));
    }
}

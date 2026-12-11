package in.fixna.platform.identity.service;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.common.web.RateLimiter;
import in.fixna.platform.identity.dto.ProductDiscoveryDtos;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.ProductAccessRequest;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.CentralTenantMembershipRepository;
import in.fixna.platform.identity.repository.ProductAccessRequestRepository;

/**
 * Product-access / assistance requests (Request Assistance workflow).
 * Identity derives from the authenticated central session; client values are
 * hints, re-validated. Per-user rate limit, de-duplication against open
 * requests, audit event without personal data. Status transitions are
 * operator-controlled; v1 exposes no client write.
 */
@Service
public class ProductAccessRequestService {

    private static final Set<String> KNOWN_TYPES = Set.of(
            ProductAccessRequest.TYPE_PRODUCT_ONBOARDING,
            ProductAccessRequest.TYPE_PRODUCT_ACCESS,
            ProductAccessRequest.TYPE_PRODUCT_INFORMATION,
            ProductAccessRequest.TYPE_PRICING_ENQUIRY,
            ProductAccessRequest.TYPE_TECHNICAL_ASSISTANCE,
            ProductAccessRequest.TYPE_OTHER);

    private static final List<String> OPEN_STATUSES = List.of(
            ProductAccessRequest.STATUS_SUBMITTED, ProductAccessRequest.STATUS_UNDER_REVIEW);

    private final CentralAccessService access;
    private final CentralTenantMembershipRepository memberships;
    private final ProductAccessRequestRepository requests;
    private final SecurityAuditService audit;
    private final RateLimiter limiter;

    public ProductAccessRequestService(CentralAccessService access,
            CentralTenantMembershipRepository memberships,
            ProductAccessRequestRepository requests,
            SecurityAuditService audit,
            @Value("${fixna.product-access-requests.rate-limit-per-hour:5}") int perHour) {
        this.access = access;
        this.memberships = memberships;
        this.requests = requests;
        this.audit = audit;
        this.limiter = new RateLimiter(Math.max(1, perHour), Duration.ofHours(1));
    }

    @Transactional
    public ProductDiscoveryDtos.AccessRequestResponse submit(UUID userId, User user,
            ProductDiscoveryDtos.CreateAccessRequest request) {
        if (!limiter.tryAcquire("user:" + userId)) {
            throw new FixnaException("RATE_LIMITED", HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests. Please try again later.");
        }
        CentralProduct product = access.requireProduct(request.getProductCode());
        String type = request.getRequestType() == null ? ""
                : request.getRequestType().trim().toUpperCase();
        if (!KNOWN_TYPES.contains(type)) {
            throw new FixnaException("INVALID_REQUEST_TYPE", HttpStatus.BAD_REQUEST,
                    "Unknown request type: " + request.getRequestType());
        }

        UUID tenantId = null;
        if (request.getTenantId() != null && !request.getTenantId().isBlank()) {
            try {
                tenantId = UUID.fromString(request.getTenantId().trim());
            } catch (IllegalArgumentException ex) {
                throw new FixnaException("TENANT_ID_INVALID", HttpStatus.BAD_REQUEST,
                        "tenantId is invalid.");
            }
            boolean ownActiveMembership = memberships.findByTenantIdAndUserId(tenantId, userId)
                    .map(m -> CentralTenantMembership.STATUS_ACTIVE.equals(m.getStatus()))
                    .orElse(false);
            if (!ownActiveMembership) {
                throw new FixnaException("TENANT_MEMBERSHIP_REQUIRED", HttpStatus.FORBIDDEN,
                        "You do not belong to this tenant.");
            }
        }

        var open = requests.findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
                userId, product.getId(), OPEN_STATUSES);
        if (!open.isEmpty()) {
            audit.record("PRODUCT_ACCESS_REQUEST_DUPLICATE", userId, tenantId, product.getProductCode());
            throw new FixnaException("ACCESS_REQUEST_ALREADY_SUBMITTED", HttpStatus.CONFLICT,
                    "You already have an open request for this product.");
        }

        // Contact email is taken from the verified central identity.
        ProductAccessRequest saved = requests.save(ProductAccessRequest.builder()
                .userId(userId)
                .productId(product.getId())
                .tenantId(tenantId)
                .requestType(type)
                .organizationName(trimToNull(request.getOrganizationName()))
                .contactName(request.getContactName().trim())
                .contactEmail(user.getEmail())
                .phone(trimToNull(request.getPhone()))
                .message(request.getMessage().trim())
                .consent(Boolean.TRUE.equals(request.getConsent()))
                .status(ProductAccessRequest.STATUS_SUBMITTED)
                .build());
        audit.record("PRODUCT_ACCESS_REQUESTED", userId, tenantId, product.getProductCode());
        return ProductDiscoveryDtos.AccessRequestResponse.of(saved, product.getProductCode());
    }

    /** Owner-only read: non-owners receive the same 404 as a missing id. */
    @Transactional(readOnly = true)
    public ProductDiscoveryDtos.AccessRequestResponse getOwn(UUID userId, UUID requestId) {
        ProductAccessRequest request = requests.findById(requestId)
                .filter(r -> userId.equals(r.getUserId()))
                .orElseThrow(() -> new FixnaException("ACCESS_REQUEST_NOT_FOUND",
                        HttpStatus.NOT_FOUND, "Request not found."));
        CentralProduct product = access.requireProductById(request.getProductId());
        return ProductDiscoveryDtos.AccessRequestResponse.of(request, product.getProductCode());
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

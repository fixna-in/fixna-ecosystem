package in.fixna.platform.identity.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.ProductAccessRequest;

/**
 * HTTP contracts for product discovery, per-user product access state, and
 * product-access requests ({@code /api/v1/platform/products/**}).
 *
 * <p>Discovery views are public-safe: registry display fields only, never
 * tenant or user data. Access views are computed server-side from the
 * authenticated central identity; an authenticated user without product
 * access receives 200 with {@code DISCOVERY_ONLY} (not 401/403).
 */
public final class ProductDiscoveryDtos {

    private ProductDiscoveryDtos() {}

    /** Public product summary (directory + switcher). */
    public record ProductSummary(
            String productCode,
            String productName,
            String tagline,
            String description,
            String statusNote,
            String productUrl,
            String status,
            int sortOrder) {

        public static ProductSummary of(CentralProduct product) {
            return new ProductSummary(
                    product.getProductCode(),
                    product.getProductName(),
                    product.getTagline(),
                    product.getDescription(),
                    product.getStatusNote(),
                    product.getProductUrl(),
                    product.getStatus(),
                    product.getSortOrder() == null ? 0 : product.getSortOrder());
        }
    }

    /** One tenant for which the caller has ACTIVE access to the product. */
    public record EligibleTenant(
            UUID tenantId,
            String tenantCode,
            String tenantName,
            String roleCode,
            List<String> permissions) {}

    /**
     * Explicit access state for (authenticated user, product). See
     * {@code ProductAccessService} for the state machine and priority order.
     */
    public record ProductAccessState(
            String productCode,
            boolean authenticated,
            boolean discoveryAccess,
            String accessState,
            boolean operationalAccess,
            UUID selectedTenantId,
            List<EligibleTenant> eligibleTenants,
            List<String> permissions,
            UUID pendingRequestId,
            String requiredAction) {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateAccessRequest {

        @NotBlank(message = "Product code is required.")
        @Size(max = 64)
        private String productCode;

        /** Optional; when supplied it must be one of the caller's ACTIVE memberships. */
        @Size(max = 64)
        private String tenantId;

        @NotBlank(message = "Request type is required.")
        @Size(max = 32)
        private String requestType;

        @Size(max = 255)
        private String organizationName;

        @NotBlank(message = "Contact name is required.")
        @Size(max = 120)
        private String contactName;

        @NotBlank(message = "Contact email is required.")
        @Email(message = "Invalid email format.")
        @Size(max = 320)
        private String contactEmail;

        @Size(max = 40)
        private String phone;

        @NotBlank(message = "Please describe your request.")
        @Size(max = 5000)
        private String message;

        @AssertTrue(message = "Please confirm we may contact you about this request.")
        private Boolean consent;

        /** Honeypot: legitimate browsers leave this empty; bots fill it. */
        private String website;
    }

    public record AccessRequestResponse(
            UUID requestId,
            String productCode,
            String status,
            String requestType,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            String message) {

        public static AccessRequestResponse of(ProductAccessRequest request, String productCode) {
            return new AccessRequestResponse(
                    request.getId(),
                    productCode,
                    request.getStatus(),
                    request.getRequestType(),
                    request.getCreatedAt(),
                    request.getUpdatedAt(),
                    "Your request has been submitted successfully. The Fixna team will review your enquiry and contact you using the details provided.");
        }
    }
}

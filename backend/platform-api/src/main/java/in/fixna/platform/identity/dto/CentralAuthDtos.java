package in.fixna.platform.identity.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * HTTP contracts for the central identity/SSO surface
 * ({@code /api/v1/platform/auth/**} session endpoints,
 * {@code /api/v1/platform/tenants/**}, invitations, entitlements).
 *
 * <p>Session-based responses deliberately carry no access token: the
 * {@code FIXNA_SESSION} cookie is the credential. The legacy Bearer-shaped
 * {@link AuthDtos.AuthResponse} is preserved on the legacy endpoints for
 * backward compatibility.
 */
public final class CentralAuthDtos {

    private CentralAuthDtos() {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoginRequest {
        @NotBlank(message = "Email is required.")
        @Email(message = "Invalid email format.")
        @Size(max = 320)
        private String email;

        @NotBlank(message = "Password is required.")
        private String password;

        /** Post-login destination; validated against the Fixna allowlist server-side. */
        private String returnTo;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SignupRequest {
        @NotBlank(message = "Name is required.")
        @Size(max = 120)
        private String name;

        @NotBlank(message = "Email is required.")
        @Email(message = "Invalid email format.")
        @Size(max = 320)
        private String email;

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters.")
        private String password;

        private String returnTo;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GoogleRequest {
        /** Google ID token (credential) from the existing OAuth application. */
        @NotBlank(message = "Google credential is required.")
        private String credential;

        private String returnTo;
    }

    /** Session login/signup/google result: user + validated return destination. */
    public record SessionAuthResponse(
            boolean ok, AuthDtos.UserView user, String returnTo, String message) {}

    /** GET /me payload — general ecosystem access view (no tenant data). */
    public record MeResponse(
            AuthDtos.UserView user,
            List<TenantSummary> tenants,
            List<ProductAccess> productAccess) {}

    public record TenantSummary(
            UUID tenantId, String tenantCode, String tenantName, String status) {}

    /** Per-tenant product access granted by membership + entitlement + role. */
    public record ProductAccess(
            UUID tenantId, String productCode, String roleCode, boolean entitled) {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateTenantRequest {
        @NotBlank(message = "Tenant name is required.")
        @Size(max = 255)
        private String tenantName;

        @NotBlank(message = "Product code is required.")
        private String productCode;
    }

    public record TenantResponse(
            UUID tenantId, String tenantCode, String tenantName, String status,
            boolean alreadyExisted) {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateInvitationRequest {
        @NotBlank(message = "Tenant id is required.")
        private String tenantId;

        @NotBlank(message = "Product code is required.")
        private String productCode;

        @NotBlank(message = "Invited email is required.")
        @Email(message = "Invalid email format.")
        @Size(max = 320)
        private String invitedEmail;

        private String roleCode;
    }

    /** Returned once at creation; carries the raw single-use token for delivery. */
    public record InvitationCreatedResponse(
            UUID invitationId, UUID tenantId, String invitedEmail, String roleCode,
            String status, OffsetDateTime expiresAt, String invitationToken) {}

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AcceptInvitationRequest {
        @NotBlank(message = "Invitation token is required.")
        private String token;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EntitlementRequest {
        @NotBlank(message = "Tenant id is required.")
        private String tenantId;

        @NotBlank(message = "Product code is required.")
        private String productCode;

        private String status;
    }

    public record EntitlementResponse(
            UUID tenantId, String productCode, String status,
            OffsetDateTime effectiveFrom, OffsetDateTime effectiveUntil) {}

    /** Active session listing for the account-security view (no token material). */
    public record SessionView(
            UUID sessionId, OffsetDateTime createdAt, OffsetDateTime lastActivityAt,
            OffsetDateTime expiresAt, String ipAddress, boolean current) {}
}

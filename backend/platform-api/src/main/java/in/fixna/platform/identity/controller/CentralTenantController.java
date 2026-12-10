package in.fixna.platform.identity.controller;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.dto.CentralAuthDtos;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.identity.service.InvitationService;
import in.fixna.platform.identity.service.TenantService;
import lombok.RequiredArgsConstructor;

/**
 * Central tenant onboarding, invitations, and entitlement administration
 * ({@code /api/v1/platform/tenants/**}, {@code /api/v1/platform/invitations/**},
 * {@code /api/v1/platform/entitlements/**}).
 *
 * <p>Any authenticated Fixna user may create a tenant (general ecosystem
 * access). Inviting, revoking memberships, and changing entitlements require
 * an ADMIN+ product role in that tenant — re-validated server-side on every
 * call via {@link CentralAccessService}; client-supplied ids are hints only.
 */
@RestController
@RequestMapping("/api/v1/platform")
@RequiredArgsConstructor
@Tag(name = "platform")
public class CentralTenantController {

    private final TenantService tenantService;
    private final InvitationService invitationService;
    private final CentralAccessService accessService;
    private final UserRepository userRepository;

    /** Scenario A: new/existing user onboards a product by creating a tenant. */
    @PostMapping("/tenants")
    public ResponseEntity<CentralAuthDtos.TenantResponse> createTenant(
            @Valid @RequestBody CentralAuthDtos.CreateTenantRequest request, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        TenantService.OnboardingResult result = tenantService.createTenant(
                userId, request.getTenantName(), request.getProductCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(new CentralAuthDtos.TenantResponse(
                result.tenant().getId(), result.tenant().getTenantCode(), result.tenant().getTenantName(),
                result.tenant().getStatus(), result.alreadyExisted()));
    }

    /** Scenario C step 1–3: tenant admin creates a single-use invitation. */
    @PostMapping("/invitations")
    public ResponseEntity<CentralAuthDtos.InvitationCreatedResponse> createInvitation(
            @Valid @RequestBody CentralAuthDtos.CreateInvitationRequest request, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        CentralTenantMembership membership = accessService.requireMembership(
                parseUuid(request.getTenantId(), "tenantId"), userId);
        var product = accessService.requireProduct(request.getProductCode());
        accessService.requireEntitlement(membership.getTenantId(), product.getId());
        accessService.requireRole(membership.getId(), product.getId(), "ADMIN");
        InvitationService.CreatedInvitation created = invitationService.createInvitation(
                membership.getTenantId(), request.getProductCode(), request.getInvitedEmail(),
                request.getRoleCode(), userId);
        var invitation = created.invitation();
        return ResponseEntity.status(HttpStatus.CREATED).body(new CentralAuthDtos.InvitationCreatedResponse(
                invitation.getId(), invitation.getTenantId(), invitation.getInvitedEmail(),
                invitation.getRoleCode(), invitation.getInvitationStatus(), invitation.getExpiresAt(),
                created.rawToken()));
    }

    /** Scenario C step 4–8: invited user accepts (must be signed in as that email). */
    @PostMapping("/invitations/accept")
    public ResponseEntity<CentralAuthDtos.TenantResponse> acceptInvitation(
            @Valid @RequestBody CentralAuthDtos.AcceptInvitationRequest request, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED,
                        "Authentication required"));
        CentralTenantMembership membership = invitationService.acceptInvitation(
                request.getToken(), userId, user.getEmail());
        var tenant = accessService.requireTenant(membership.getTenantId());
        return ResponseEntity.ok(new CentralAuthDtos.TenantResponse(
                tenant.getId(), tenant.getTenantCode(), tenant.getTenantName(), tenant.getStatus(), false));
    }

    /**
     * Admin operation: grants/updates a tenant's product entitlement.
     * Requires ADMIN+ in that tenant for the product (server-side).
     */
    @PostMapping("/entitlements")
    public CentralAuthDtos.EntitlementResponse grantEntitlement(
            @Valid @RequestBody CentralAuthDtos.EntitlementRequest request, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        UUID tenantId = parseUuid(request.getTenantId(), "tenantId");
        CentralTenantMembership membership = accessService.requireMembership(tenantId, userId);
        var product = accessService.requireProduct(request.getProductCode());
        accessService.requireRole(membership.getId(), product.getId(), "ADMIN");
        var saved = tenantService.grantEntitlement(
                tenantId, request.getProductCode(), request.getStatus(), null, userId);
        return new CentralAuthDtos.EntitlementResponse(
                saved.getTenantId(), product.getProductCode(), saved.getEntitlementStatus(),
                saved.getEffectiveFrom(), saved.getEffectiveUntil());
    }

    /**
     * Access probe for product shells (Scenario B/D): reports whether the
     * caller may enter {@code productCode} in {@code tenantId} and with which
     * role — never throws for ordinary denials, so onboarding UIs can branch
     * (dashboard vs onboarding vs invitation) without an auth error.
     */
    @GetMapping("/access")
    public AccessProbe access(Authentication authentication,
            @org.springframework.web.bind.annotation.RequestParam String productCode,
            @org.springframework.web.bind.annotation.RequestParam(required = false) UUID tenantId) {
        UUID userId = currentUserId(authentication);
        var product = accessService.requireProduct(productCode);
        if (tenantId != null) {
            boolean entitled = false;
            String role = null;
            try {
                var entitlement = accessService.requireEntitlement(tenantId, product.getId());
                entitled = entitlement != null;
                var membership = accessService.requireMembership(tenantId, userId);
                role = CentralAccessService.highestRole(accessService.rolesFor(membership.getId(), product.getId()));
            } catch (FixnaException denied) {
                entitled = false;
            }
            return new AccessProbe(product.getProductCode(), tenantId, entitled && role != null, role, entitled);
        }
        List<UUID> tenantIds = tenantService.membershipsOfUser(userId).stream()
                .map(CentralTenantMembership::getTenantId).toList();
        return new AccessProbe(product.getProductCode(), null, !tenantIds.isEmpty(), null, false);
    }

    public record AccessProbe(String productCode, UUID tenantId, boolean hasAccess,
                              String roleCode, boolean entitled) {}

    // ── Helpers ────────────────────────────────────────────────────────────

    private UUID parseUuid(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new FixnaException("TENANT_ID_REQUIRED", HttpStatus.BAD_REQUEST, field + " is required.");
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ex) {
            throw new FixnaException("TENANT_ID_INVALID", HttpStatus.BAD_REQUEST, field + " is invalid.");
        }
    }

    private UUID currentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof in.fixna.platform.localboost.common.tenant.AuthenticatedUser au) {
            return au.userId();
        }
        if (principal instanceof String text) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException ignored) {
                // fall through to unauthorized
            }
        }
        throw new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "Authentication required");
    }
}

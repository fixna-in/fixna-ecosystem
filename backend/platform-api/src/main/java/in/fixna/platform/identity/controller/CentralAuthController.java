package in.fixna.platform.identity.controller;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.dto.AuthDtos;
import in.fixna.platform.identity.dto.CentralAuthDtos;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenant;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantProductEntitlement;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.AuthService;
import in.fixna.platform.identity.service.CentralAccessService;
import in.fixna.platform.identity.service.SecurityAuditService;
import in.fixna.platform.identity.service.TenantService;
import in.fixna.platform.identity.session.FixnaSessionCookieService;
import in.fixna.platform.identity.session.GoogleTokenVerifier;
import in.fixna.platform.identity.session.ReturnToValidator;
import in.fixna.platform.identity.session.SessionService;
import lombok.RequiredArgsConstructor;

/**
 * Central authentication + SSO endpoints ({@code /api/v1/platform/auth/**}).
 *
 * <p>Email/password and Google sign-in resolve to one central
 * {@code platform.users} identity and mint the shared server-side
 * {@code FIXNA_SESSION} cookie — one login is valid across every trusted
 * Fixna subdomain. Logout is server-side and global: the session row is
 * revoked first, then the cookie is cleared with its exact attributes.
 * Controllers stay thin: all business rules live in services.
 */
@RestController
@RequestMapping("/api/v1/platform/auth")
@RequiredArgsConstructor
@Tag(name = "platform")
public class CentralAuthController {

    private final AuthService authService;
    private final SessionService sessionService;
    private final FixnaSessionCookieService cookieService;
    private final GoogleTokenVerifier googleVerifier;
    private final ReturnToValidator returnToValidator;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final CentralAccessService accessService;
    private final SecurityAuditService audit;

    // ── Session-minting endpoints (cookie credential; no Bearer token) ─────

    @PostMapping("/login")
    public ResponseEntity<CentralAuthDtos.SessionAuthResponse> login(
            @Valid @RequestBody CentralAuthDtos.LoginRequest request,
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "PLATFORM") String product,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        AuthService.AuthOutcome outcome;
        try {
            outcome = authService.authenticate(request.getEmail(), request.getPassword(), product);
        } catch (IllegalArgumentException ex) {
            audit.record("LOGIN_FAILED", null, null, product);
            throw new FixnaException("INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED, ex.getMessage());
        }
        return sessionEstablished(outcome.user(), request.getReturnTo(), product,
                httpRequest, httpResponse, "LOGIN_SUCCESS", "Login successful.");
    }

    @PostMapping("/signup")
    public ResponseEntity<CentralAuthDtos.SessionAuthResponse> signup(
            @Valid @RequestBody CentralAuthDtos.SignupRequest request,
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "PLATFORM") String product,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        AuthService.AuthOutcome outcome;
        try {
            outcome = authService.register(request.getName(), request.getEmail(), request.getPassword(), product);
        } catch (IllegalArgumentException ex) {
            throw new FixnaException("EMAIL_ALREADY_REGISTERED", HttpStatus.CONFLICT, ex.getMessage());
        }
        audit.record("USER_REGISTERED", outcome.user().getId(), null, product);
        return sessionEstablished(outcome.user(), request.getReturnTo(), product,
                httpRequest, httpResponse, "SIGNUP_SUCCESS", "Account created successfully.");
    }

    @PostMapping("/google")
    public ResponseEntity<CentralAuthDtos.SessionAuthResponse> google(
            @Valid @RequestBody CentralAuthDtos.GoogleRequest request,
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "PLATFORM") String product,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        GoogleTokenVerifier.GoogleIdentity identity = googleVerifier.verify(request.getCredential());
        boolean existed = userRepository.findByGoogleId(identity.sub()).isPresent()
                || userRepository.findByEmail(identity.email()).isPresent();
        AuthService.AuthOutcome outcome = authService.processGoogleOAuth(
                identity.sub(), identity.email(), identity.name(), product);
        if (!existed) {
            audit.record("USER_REGISTERED", outcome.user().getId(), null, product);
        }
        return sessionEstablished(outcome.user(), request.getReturnTo(), product,
                httpRequest, httpResponse, "GOOGLE_AUTH_SUCCESS", "Google sign-in successful.");
    }

    // ── Authenticated identity surface ─────────────────────────────────────

    /** Current user + tenant memberships + per-product access (ecosystem view). */
    @GetMapping("/me")
    public CentralAuthDtos.MeResponse me(Authentication authentication) {
        UUID userId = currentUserId(authentication);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED,
                        "Authentication required"));
        List<CentralTenantMembership> memberships = tenantService.membershipsOfUser(userId);
        List<CentralAuthDtos.TenantSummary> tenantSummaries = new ArrayList<>();
        List<CentralAuthDtos.ProductAccess> productAccess = new ArrayList<>();
        for (CentralTenantMembership membership : memberships) {
            CentralTenant tenant;
            try {
                tenant = accessService.requireTenant(membership.getTenantId());
            } catch (FixnaException ignored) {
                continue; // suspended/disabled tenant drops out of the view
            }
            tenantSummaries.add(new CentralAuthDtos.TenantSummary(
                    tenant.getId(), tenant.getTenantCode(), tenant.getTenantName(), tenant.getStatus()));
            for (CentralTenantProductEntitlement entitlement
                    : tenantService.entitlementsOfTenant(membership.getTenantId())) {
                CentralProduct entitlementProduct = accessService.requireProductById(entitlement.getProductId());
                Set<String> roles = accessService.rolesFor(membership.getId(), entitlementProduct.getId());
                productAccess.add(new CentralAuthDtos.ProductAccess(
                        membership.getTenantId(), entitlementProduct.getProductCode(),
                        CentralAccessService.highestRole(roles),
                        entitlement.isCurrentlyEffective(OffsetDateTime.now())));
            }
        }
        return new CentralAuthDtos.MeResponse(AuthDtos.UserView.of(user), tenantSummaries, productAccess);
    }

    /**
     * Global logout (mandatory, server-side): revokes the current session in
     * the central store first — a retained copy of the cookie can never
     * authenticate again — then clears the cookie with exact attributes.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) {
        String rawToken = cookieService.readRawToken(request);
        if (rawToken != null) {
            sessionService.revokeByRawToken(rawToken);
        }
        UUID userId = tryCurrentUserId(authentication);
        if (userId != null) {
            audit.record("LOGOUT", userId, null, null);
        }
        cookieService.clear(response);
        return ResponseEntity.noContent().build();
    }

    /** Revokes every session of the current user (all devices/products). */
    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(HttpServletResponse response, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        sessionService.revokeAllForUser(userId);
        audit.record("LOGOUT_ALL_SESSIONS", userId, null, null);
        cookieService.clear(response);
        return ResponseEntity.noContent().build();
    }

    /** Lists the current user's active sessions (no token material exposed). */
    @GetMapping("/sessions")
    public List<CentralAuthDtos.SessionView> sessions(HttpServletRequest request, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        String rawToken = cookieService.readRawToken(request);
        UUID currentSessionId = rawToken == null ? null
                : sessionService.validate(rawToken).map(SessionService.ValidatedSession::sessionId).orElse(null);
        final UUID currentId = currentSessionId;
        return sessionService.listActive(userId).stream()
                .map(s -> new CentralAuthDtos.SessionView(
                        s.getId(), s.getCreatedAt(), s.getLastActivityAt(), s.getExpiresAt(),
                        s.getIpAddress(), s.getId().equals(currentId)))
                .toList();
    }

    /** Revokes one of the current user's own sessions by id. */
    @PostMapping("/sessions/revoke")
    public ResponseEntity<Void> revokeSession(@RequestBody java.util.Map<String, String> body,
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        UUID userId = currentUserId(authentication);
        String raw = body == null ? null : body.get("sessionId");
        if (raw == null || raw.isBlank()) {
            throw new FixnaException("SESSION_ID_REQUIRED", HttpStatus.BAD_REQUEST, "sessionId is required.");
        }
        UUID target;
        try {
            target = UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new FixnaException("SESSION_ID_INVALID", HttpStatus.BAD_REQUEST, "sessionId is invalid.");
        }
        boolean owned = sessionService.listActive(userId).stream().anyMatch(s -> s.getId().equals(target));
        if (!owned) {
            throw new FixnaException("SESSION_NOT_FOUND", HttpStatus.NOT_FOUND, "Session not found.");
        }
        sessionService.revoke(target);
        audit.record("SESSION_REVOKED", userId, null, null);
        String rawToken = cookieService.readRawToken(request);
        boolean revokedCurrent = rawToken != null && target.equals(
                sessionService.validate(rawToken).map(SessionService.ValidatedSession::sessionId).orElse(null));
        if (revokedCurrent) {
            cookieService.clear(response);
        }
        return ResponseEntity.noContent().build();
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private ResponseEntity<CentralAuthDtos.SessionAuthResponse> sessionEstablished(
            User user, String returnTo, String product, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse, String auditEvent, String message) {
        SessionService.CreatedSession created = sessionService.create(
                user.getId(), clientIp(httpRequest), httpRequest.getHeader("User-Agent"));
        cookieService.issue(httpResponse, created.rawToken());
        audit.record(auditEvent, user.getId(), null, product);
        return ResponseEntity.ok(new CentralAuthDtos.SessionAuthResponse(
                true, AuthDtos.UserView.of(user), returnToValidator.validate(returnTo), message));
    }

    private UUID currentUserId(Authentication authentication) {
        UUID userId = tryCurrentUserId(authentication);
        if (userId == null) {
            throw new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return userId;
    }

    private UUID tryCurrentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof in.fixna.platform.localboost.common.tenant.AuthenticatedUser au) {
            return au.userId();
        }
        if (principal instanceof String text) {
            try {
                return UUID.fromString(text);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
        return null;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

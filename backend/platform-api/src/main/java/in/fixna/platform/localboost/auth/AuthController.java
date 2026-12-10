package in.fixna.platform.localboost.auth;

import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.service.CentralSessionExchangeService;
import in.fixna.platform.localboost.auth.dto.AuthResponse;
import in.fixna.platform.localboost.auth.dto.LoginRequest;
import in.fixna.platform.localboost.auth.dto.RefreshRequest;
import in.fixna.platform.localboost.auth.dto.RegisterRequest;
import in.fixna.platform.localboost.common.tenant.AuthenticatedUser;
import in.fixna.platform.common.web.FixnaException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Public auth endpoints. Thin HTTP translation ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â all logic lives in
 * {@link AuthService}. Rate limiting is enforced at the gateway (CORS/rate
 * rules per security policy) and login failures share one generic message.
 */
@RestController
@RequestMapping("/api/v1/localboost/auth")
@Tag(name = "auth", description = "Registration, login, refresh and logout")
public class AuthController {

    private final AuthService authService;
    private final CentralSessionExchangeService sessionExchange;
    private final CurrentUserResolver currentUser;

    public AuthController(AuthService authService,
                          CentralSessionExchangeService sessionExchange,
                          CurrentUserResolver currentUser) {
        this.authService = authService;
        this.sessionExchange = sessionExchange;
        this.currentUser = currentUser;
    }

    /** Optional tenant hint for session-exchange (re-validated server-side). */
    public record SessionExchangeRequest(UUID tenantId) {}

    @Operation(summary = "Exchange central FIXNA_SESSION for a LocalBoost credential (SSO bridge)",
            description = "Requires a valid central session (or central Bearer). Resolves the "
                    + "caller's LocalBoost entitlement server-side, lazily links the module "
                    + "user, and returns the standard LocalBoost Bearer pair. Returns 403 "
                    + "PRODUCT_ACCESS_REQUIRED when the caller has no LocalBoost entitlement.")
    @PostMapping("/session-exchange")
    public ResponseEntity<AuthResponse> sessionExchange(
            Authentication authentication,
            @RequestBody(required = false) SessionExchangeRequest request) {
        UUID centralUserId = currentUser.requireUserId(authentication);
        var ctx = sessionExchange.resolve(centralUserId, "LOCALBOOST",
                request == null ? null : request.tenantId());
        return ResponseEntity.ok(authService.exchangeFromCentral(
                ctx.email(), ctx.displayName(), ctx.centralTenantName(), ctx.highestRole()));
    }

    @Operation(summary = "Register user + tenant (US-001, US-002)")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @Operation(summary = "Login with email + password")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @Operation(summary = "Rotate refresh token (single-use)")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @Operation(summary = "Logout ÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬ÃƒÂ¢Ã¢â€šÂ¬Ã‚Â revokes all refresh tokens",
            description = "Requires a Bearer access token and active tenant membership. "
                    + "Returns 204 on success, 401 for missing/invalid authentication, "
                    + "or 403 for revoked membership.")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            throw new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        authService.logout(principal.userId(), principal.tenantId());
        return ResponseEntity.noContent().build();
    }
}

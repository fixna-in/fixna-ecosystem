package in.fixna.platform.consulting.identity.auth;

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

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.service.CentralSessionExchangeService;
import in.fixna.platform.consulting.identity.auth.dto.AuthResponse;
import in.fixna.platform.consulting.identity.auth.dto.LoginRequest;
import in.fixna.platform.consulting.identity.auth.dto.RefreshRequest;
import in.fixna.platform.consulting.identity.auth.dto.RegisterRequest;
import in.fixna.platform.consulting.tenancy.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
// Consolidated mapping: LocalBoost owns /api/v1/auth/* in the shared JVM;
// Consulting auth is served under /api/v1/consulting/auth/* (identical
// request/response contracts). See API_COMPATIBILITY_REPORT.md.
@RequestMapping("/api/v1/consulting/auth")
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

    @Operation(summary = "Exchange central FIXNA_SESSION for a Consulting staff credential (SSO bridge)",
            description = "Requires a valid central session (or central Bearer). Resolves the "
                    + "caller's Consulting entitlement server-side, lazily links the module "
                    + "user, and returns the standard staff Bearer pair (never a portal token). "
                    + "Returns 403 PRODUCT_ACCESS_REQUIRED when the caller has no entitlement.")
    @PostMapping("/session-exchange")
    public ResponseEntity<AuthResponse> sessionExchange(
            Authentication authentication,
            @RequestBody(required = false) SessionExchangeRequest request) {
        UUID centralUserId = currentUser.requireUserId(authentication);
        var ctx = sessionExchange.resolve(centralUserId, "CONSULTING",
                request == null ? null : request.tenantId());
        return ResponseEntity.ok(authService.exchangeFromCentral(
                ctx.email(), ctx.displayName(), ctx.centralTenantName(), ctx.highestRole()));
    }

    @Operation(summary = "Register user + consulting workspace")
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

    @Operation(summary = "Logout Ã¢â‚¬â€ revokes all refresh tokens")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthenticatedUser principal) {
        if (principal == null) {
            throw new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        authService.logout(principal.userId(), principal.tenantId());
        return ResponseEntity.noContent().build();
    }
}

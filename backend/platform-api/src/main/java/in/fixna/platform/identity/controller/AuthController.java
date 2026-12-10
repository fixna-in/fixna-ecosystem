package in.fixna.platform.identity.controller;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.identity.dto.AuthDtos;
import in.fixna.platform.identity.service.AuthService;
import in.fixna.platform.identity.session.FixnaSessionCookieService;
import in.fixna.platform.identity.session.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Legacy shared platform identity endpoints (corporate site), preserved
 * verbatim for backward compatibility and now also minting the central
 * {@code FIXNA_SESSION} cookie so existing Bearer clients transparently gain
 * SSO. New clients use {@link CentralAuthController} cookie endpoints.
 *
 * <p>Signup: the canonical {@code POST /api/v1/platform/auth/signup} path is
 * owned by {@link CentralAuthController} (cookie-session contract). The
 * legacy Bearer-shaped signup lives at {@code POST
 * /api/v1/platform/auth/legacy/signup} — same service + cookie minting,
 * preserved response shape. (Two handlers on one path would be an ambiguous
 * mapping and fail startup.)
 * Module-prefixed under {@code /api/v1/platform/auth}; responses carry a JWT
 * in addition to the user view.
 */
@RestController
@RequestMapping("/api/v1/platform/auth")
@RequiredArgsConstructor
@Tag(name = "platform")
public class AuthController {

    private final AuthService authService;
    private final SessionService sessionService;
    private final FixnaSessionCookieService cookieService;

    @PostMapping("/legacy/signup")
    public ResponseEntity<AuthDtos.AuthResponse> signup(
            @Valid @RequestBody AuthDtos.SignupRequest request,
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "platform") String product,
            HttpServletRequest httpRequest,
            jakarta.servlet.http.HttpServletResponse httpResponse) {
        try {
            var outcome = authService.register(request.getName(), request.getEmail(), request.getPassword(), product);
            issueCentralSession(outcome, httpRequest, httpResponse);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + outcome.accessToken())
                    .body(new AuthDtos.AuthResponse(true, AuthDtos.UserView.of(outcome.user()),
                            outcome.accessToken(), "Bearer", "Account created successfully."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(new AuthDtos.AuthResponse(false, null, null, null, e.getMessage()));
        }
    }

    // Each product module owns its tenant-scoped login under its own prefix
    // (localboost: /api/v1/localboost/auth/login, consulting:
    // /api/v1/consulting/auth/login, ...). Shared platform identity login
    // lives at /api/v1/platform/auth/platform/login to avoid an ambiguous
    // mapping; fixna-web calls the backend via its own BFF route, so no
    // client contract changes. See API_COMPATIBILITY_REPORT.md.
    @PostMapping("/platform/login")
    public ResponseEntity<AuthDtos.AuthResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "platform") String product,
            HttpServletRequest httpRequest,
            jakarta.servlet.http.HttpServletResponse httpResponse) {
        try {
            var outcome = authService.authenticate(request.getEmail(), request.getPassword(), product);
            issueCentralSession(outcome, httpRequest, httpResponse);
            return ResponseEntity.ok()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + outcome.accessToken())
                    .body(new AuthDtos.AuthResponse(true, AuthDtos.UserView.of(outcome.user()),
                            outcome.accessToken(), "Bearer", "Login successful."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AuthDtos.AuthResponse(false, null, null, null, e.getMessage()));
        }
    }

    /** Mints the central SSO session alongside the legacy Bearer response. */
    private void issueCentralSession(AuthService.AuthOutcome outcome, HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
        SessionService.CreatedSession created = sessionService.create(
                outcome.user().getId(), ip, request.getHeader("User-Agent"));
        cookieService.issue(response, created.rawToken());
    }
}

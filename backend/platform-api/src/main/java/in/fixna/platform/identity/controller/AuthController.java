package in.fixna.platform.identity.controller;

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
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Shared platform identity endpoints (corporate site + future product SSO).
 * Module-prefixed under {@code /api/v1/platform/auth} to avoid collisions
 * with per-product auth controllers; responses carry a JWT in addition to
 * the user view.
 */
@RestController
@RequestMapping("/api/v1/platform/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<AuthDtos.AuthResponse> signup(
            @Valid @RequestBody AuthDtos.SignupRequest request,
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "platform") String product) {
        try {
            var outcome = authService.register(request.getName(), request.getEmail(), request.getPassword(), product);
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
            @RequestHeader(value = "X-Fixna-Product", defaultValue = "platform") String product) {
        try {
            var outcome = authService.authenticate(request.getEmail(), request.getPassword(), product);
            return ResponseEntity.ok()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + outcome.accessToken())
                    .body(new AuthDtos.AuthResponse(true, AuthDtos.UserView.of(outcome.user()),
                            outcome.accessToken(), "Bearer", "Login successful."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AuthDtos.AuthResponse(false, null, null, null, e.getMessage()));
        }
    }
}

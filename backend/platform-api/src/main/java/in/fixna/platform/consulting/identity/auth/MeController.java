package in.fixna.platform.consulting.identity.auth;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.consulting.tenancy.TenantContext;
import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Current authenticated staff profile (fully-central auth,
 * CENTRAL_AUTH_PROGRESS.md Chunk 6). Identity comes from the central
 * {@code platform.users} row resolved from the security context via
 * {@link CurrentUserResolver} — never from client input and never from a
 * consulting-module user row (staff module auth deleted; the client portal
 * keeps its own separate token flow until Chunk 7). Tenant scope comes from
 * the consulting {@link TenantContext} populated per-request by
 * {@code CentralProductContextFilter} with CENTRAL ids. Response shape mirrors
 * the other product {@code /me} endpoints (central {@code name} is split into
 * first/last for compatibility).
 */
@RestController
@RequestMapping("/api/v1/consulting")
@Tag(name = "consulting")
public class MeController {

    public record MeResponse(UUID id, String email, String firstName, String lastName) {}

    private final UserRepository centralUsers;
    private final CurrentUserResolver currentUser;

    public MeController(UserRepository centralUsers, CurrentUserResolver currentUser) {
        this.centralUsers = centralUsers;
        this.currentUser = currentUser;
    }

    @Operation(summary = "Current authenticated staff user")
    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        UUID userId = currentUser.requireUserId(authentication);
        // Tenant scope is entitlement-proven by CentralProductContextFilter
        // before this controller runs; require it so a missing scope fails
        // closed instead of leaking a profile outside the product context.
        TenantContext.requireTenantId();
        User user = centralUsers.findById(userId)
                .orElseThrow(() -> new FixnaException(
                        "NOT_FOUND", HttpStatus.NOT_FOUND, "User no longer exists"));
        String firstName = null;
        String lastName = null;
        if (user.getName() != null && !user.getName().isBlank()) {
            String[] parts = user.getName().trim().split("\\s+", 2);
            firstName = parts[0];
            lastName = parts.length > 1 ? parts[1] : null;
        }
        return new MeResponse(user.getId(), user.getEmail(), firstName, lastName);
    }
}

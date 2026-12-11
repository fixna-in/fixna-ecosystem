package in.fixna.platform.hospitality.auth;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.hospitality.auth.dto.MeResponse;
import in.fixna.platform.hospitality.tenant.TenantContext;
import in.fixna.platform.identity.controller.CurrentUserResolver;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Current-user profile for the authenticated session (fully-central auth,
 * CENTRAL_AUTH_PROGRESS.md Chunk 2). Identity comes from the central
 * {@code platform.users} row resolved from the security context — never from
 * client input and never from a hospitality-module user row. Tenant/role come
 * from the hospitality {@link TenantContext} populated per-request by
 * {@code CentralProductContextFilter} with CENTRAL ids. Response shape is
 * unchanged from the module-auth era (central {@code name} is split into
 * first/last for compatibility).
 */
@Tag(name = "hospitality")
@RestController
@RequestMapping("/api/v1/hospitality/me")
public class MeController {

    private final UserRepository centralUsers;
    private final CurrentUserResolver currentUser;

    public MeController(UserRepository centralUsers, CurrentUserResolver currentUser) {
        this.centralUsers = centralUsers;
        this.currentUser = currentUser;
    }

    @Operation(summary = "Profile of the authenticated user (email, names, tenant scope)")
    @GetMapping
    public ResponseEntity<MeResponse> me(Authentication authentication) {
        UUID userId = currentUser.requireUserId(authentication);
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
        return ResponseEntity.ok(new MeResponse(
                user.getId(),
                user.getEmail(),
                firstName,
                lastName,
                TenantContext.requireTenantId(),
                TenantContext.currentRole().name()));
    }
}

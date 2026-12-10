package in.fixna.platform.identity.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import in.fixna.platform.common.web.FixnaException;

/**
 * Resolves the authenticated central user id from the security context.
 * Supports both principal shapes produced by the platform filters: the
 * central session principal (user-id string) and module tenant-token
 * principals ({@code AuthenticatedUser}). Client-supplied ids are never used.
 */
@Component
public class CurrentUserResolver {

    public UUID requireUserId(Authentication authentication) {
        UUID userId = tryUserId(authentication);
        if (userId == null) {
            throw new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED,
                    "Authentication required");
        }
        return userId;
    }

    public UUID tryUserId(Authentication authentication) {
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
}

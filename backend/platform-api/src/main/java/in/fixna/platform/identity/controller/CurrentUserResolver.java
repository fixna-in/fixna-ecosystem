package in.fixna.platform.identity.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import in.fixna.platform.common.web.FixnaException;

/**
 * Resolves the authenticated central user id from the security context.
 * The only principal shape produced by the platform filters is the central
 * user-id string (cookie session or Bearer). Client-supplied ids are never
 * used.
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

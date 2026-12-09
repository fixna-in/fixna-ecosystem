package in.fixna.platform.localboost.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.auth.TenantTokenAuthenticator;
import in.fixna.platform.localboost.common.tenant.AuthenticatedUser;
import in.fixna.platform.tenant.MembershipRole;

import lombok.RequiredArgsConstructor;

/**
 * LocalBoost tenant-token authentication for the consolidated filter chain.
 * Verbatim standalone semantics: verify with the module JWT contract, then
 * re-check membership server-side so revoked grants fail closed even with a
 * live token. Returns {@code null} for tokens that are not LocalBoost
 * tenant-scoped access tokens (other modules / shared identity).
 */
@Component
@RequiredArgsConstructor
public class LocalBoostTenantTokenAuthenticator implements TenantTokenAuthenticator {

    private final JwtService jwt;
    private final MembershipLookup memberships;

    @Override
    public org.springframework.security.authentication.UsernamePasswordAuthenticationToken authenticate(String token) {
        JwtService.VerifiedToken verified;
        try {
            verified = jwt.verify(token, "access");
        } catch (InvalidTokenException ex) {
            // Not a LocalBoost access token (wrong typ / not ours): let the
            // shared filter try other modules / plain identity auth. A
            // LocalBoost-format token with a revoked membership still fails
            // closed below with 403.
            return null;
        }
        if (verified.tenantId() == null) {
            return null;
        }
        MembershipRole role = memberships
                .roleFor(verified.tenantId(), verified.userId())
                .orElseThrow(() -> new FixnaException(
                        "FORBIDDEN", HttpStatus.FORBIDDEN, "Membership was revoked"));
        in.fixna.platform.common.tenant.TenantContext.set(verified.tenantId(), verified.userId(), role);
        AuthenticatedUser principal = new AuthenticatedUser(verified.userId(), verified.tenantId(), role);
        return new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                principal, null,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(
                        "ROLE_" + role.name())));
    }
}
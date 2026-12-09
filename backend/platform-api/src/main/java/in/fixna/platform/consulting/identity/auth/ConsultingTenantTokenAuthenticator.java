package in.fixna.platform.consulting.identity.auth;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.consulting.rbac.Role;
import in.fixna.platform.consulting.tenancy.AuthenticatedUser;
import in.fixna.platform.consulting.tenancy.TenantContext;
import in.fixna.platform.identity.auth.TenantTokenAuthenticator;

import lombok.RequiredArgsConstructor;

/**
 * Consulting tenant-token authentication for the consolidated filter chain.
 * Verbatim standalone semantics (portal vs workspace membership, fail-closed
 * 403 on revocation, module {@link TenantContext} population). Returns
 * {@code null} for tokens that are not Consulting tenant access tokens.
 */
@Component
@RequiredArgsConstructor
public class ConsultingTenantTokenAuthenticator implements TenantTokenAuthenticator {

    private final JwtService jwt;
    private final MembershipLookup memberships;

    @Override
    public UsernamePasswordAuthenticationToken authenticate(String token) {
        JwtService.VerifiedToken verified;
        try {
            verified = jwt.verify(token, "access");
        } catch (InvalidTokenException ex) {
            return null;
        }
        if (verified.tenantId() == null) {
            return null;
        }
        Role role;
        if (verified.clientId() != null) {
            role = memberships
                    .portalRoleFor(verified.tenantId(), verified.userId(), verified.clientId())
                    .orElseThrow(() -> new FixnaException(
                            "FORBIDDEN", HttpStatus.FORBIDDEN, "Portal membership was revoked"));
        } else {
            role = memberships
                    .roleFor(verified.tenantId(), verified.userId())
                    .orElseThrow(() -> new FixnaException(
                            "FORBIDDEN", HttpStatus.FORBIDDEN, "Membership was revoked"));
        }
        TenantContext.set(verified.tenantId(), verified.userId(), role, verified.clientId());
        AuthenticatedUser principal = new AuthenticatedUser(
                verified.userId(), verified.tenantId(), role, verified.clientId());
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }
}
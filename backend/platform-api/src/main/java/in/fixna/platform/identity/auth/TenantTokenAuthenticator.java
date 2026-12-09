package in.fixna.platform.identity.auth;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

/**
 * Module SPI invoked by the single shared JWT filter for tenant-scoped
 * tokens. Implementations verify the token with their module contract,
 * re-check membership server-side (failing closed with
 * {@code FixnaException} 401/403 exactly like the standalone per-API
 * filters), populate their module tenant context, and return a ready
 * {@link UsernamePasswordAuthenticationToken} carrying their module
 * principal type. Return {@code null} when the token is not this module's
 * tenant token. The shared filter only installs the returned token and
 * clears the shared {@code TenantContext} afterwards; module contexts are
 * cleared by the authenticating module's filter semantics via the shared
 * filter's finally block contract (see JwtAuthenticationFilter).
 */
public interface TenantTokenAuthenticator {

    UsernamePasswordAuthenticationToken authenticate(String token);
}
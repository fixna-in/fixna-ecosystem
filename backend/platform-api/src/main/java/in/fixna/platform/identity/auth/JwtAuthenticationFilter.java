package in.fixna.platform.identity.auth;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import in.fixna.platform.common.tenant.TenantContext;
import in.fixna.platform.common.web.ApiError;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.common.web.RequestIdFilter;
import in.fixna.platform.localboost.common.tenant.AuthenticatedUser;
import in.fixna.platform.tenant.MembershipRole;
import lombok.RequiredArgsConstructor;

/**
 * Validates the platform Bearer token once per request — the single JWT
 * filter for the consolidated app (spec section 8). Tokens carrying
 * server-issued {@code tenantId}/{@code role} claims are delegated to the
 * module {@link TenantTokenAuthenticator} (when present), which re-checks
 * membership server-side and fails closed — the token alone never grants
 * product access. Authenticated tenant tokens also populate the shared
 * {@link TenantContext} and an {@link AuthenticatedUser} principal.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final java.util.List<TenantTokenAuthenticator> tenantAuthenticators;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/api/v1/health")
                || path.startsWith("/actuator/")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String header = request.getHeader("Authorization");
            if (StringUtils.hasText(header) && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
                String token = header.substring(7);
                if (jwtService.isValid(token)) {
                    authenticate(token);
                }
            }
            chain.doFilter(request, response);
        } catch (FixnaException ex) {
            // Module authenticators fail closed with FixnaException (e.g. 403
            // revoked membership). Render the standard envelope directly —
            // @RestControllerAdvice does not see filter-phase exceptions.
            response.setStatus(ex.getStatus().value());
            response.setContentType("application/json");
            new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                    .writeValue(response.getOutputStream(), new ApiError(
                            java.time.OffsetDateTime.now(),
                            ex.getStatus().value(),
                            ex.getCode(),
                            ex.getMessage(),
                            request.getRequestURI(),
                            org.slf4j.MDC.get(RequestIdFilter.REQUEST_ID_ATTRIBUTE)));
        } finally {
            TenantContext.clear();
            in.fixna.platform.consulting.tenancy.TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private void authenticate(String token) {
        for (TenantTokenAuthenticator authenticator : tenantAuthenticators) {
            UsernamePasswordAuthenticationToken authentication = authenticator.authenticate(token);
            if (authentication != null) {
                SecurityContextHolder.getContext().setAuthentication(authentication);
                return;
            }
        }
        try {
            var verified = jwtService.verify(token, "access");
            if (verified.tenantId() != null && verified.role() != null) {
                MembershipRole role = MembershipRole.valueOf(verified.role());
                TenantContext.set(verified.tenantId(), verified.userId(), role);
                var principal = new AuthenticatedUser(verified.userId(), verified.tenantId(), role);
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                principal, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
                return;
            }
        } catch (RuntimeException ignored) {
            // Not a tenant-scoped access token (e.g. shared identity token
            // without tenant claims): fall through to plain authentication.
        }
        var auth = new UsernamePasswordAuthenticationToken(
                jwtService.userIdOf(token).toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}

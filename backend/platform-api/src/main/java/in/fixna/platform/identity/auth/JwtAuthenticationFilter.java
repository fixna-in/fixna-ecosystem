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

import in.fixna.platform.common.web.ApiError;
import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.common.web.RequestIdFilter;
import lombok.RequiredArgsConstructor;

/**
 * Validates the platform Bearer token once per request — the single JWT
 * filter for the consolidated app (spec section 8).
 *
 * <p>Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 8): every Bearer token
 * is a central platform token; a valid one simply authenticates as the plain
 * central userId principal ({@code ROLE_USER}, the cookie-session equivalent).
 * The retired {@code TenantTokenAuthenticator} SPI (module tenant tokens,
 * deleted with the last implementor in Chunk 7) and the generic
 * tenant-claims path (deleted in Chunk 4) are gone — product access is never
 * granted by this filter; it is resolved per-request downstream by
 * {@code CentralProductContextFilter} from the central entitlement.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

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
            // Fail closed with the standard envelope — @RestControllerAdvice
            // does not see filter-phase exceptions.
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
            in.fixna.platform.common.tenant.TenantContext.clear();
            in.fixna.platform.consulting.tenancy.TenantContext.clear();
            SecurityContextHolder.clearContext();
        }
    }

    private void authenticate(String token) {
        // Fully-central (Chunk 8): every valid Bearer is a central token, so
        // the principal is always the plain central userId string. No tenant
        // claims are honored here; product scope comes from the central
        // entitlement via CentralProductContextFilter, never from the token.
        var auth = new UsernamePasswordAuthenticationToken(
                jwtService.userIdOf(token).toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}

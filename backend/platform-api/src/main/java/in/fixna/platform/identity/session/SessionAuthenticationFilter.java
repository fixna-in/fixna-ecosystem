package in.fixna.platform.identity.session;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import lombok.RequiredArgsConstructor;

/**
 * Authenticates requests carrying the central {@code FIXNA_SESSION} cookie.
 *
 * <p>Runs <em>after</em> {@code JwtAuthenticationFilter}: an explicit Bearer
 * token always wins (existing product clients keep working unchanged), and
 * the cookie is consulted only when the security context is still empty.
 * The validated session is exposed as a request attribute for logout and
 * audit flows. Revoked/expired sessions simply do not authenticate
 * (fail closed) — subsequent authorization produces the standard 401.
 */
@Component
@RequiredArgsConstructor
public class SessionAuthenticationFilter extends OncePerRequestFilter {

    private final SessionService sessionService;
    private final FixnaSessionCookieService cookieService;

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
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String rawToken = cookieService.readRawToken(request);
            if (rawToken != null) {
                sessionService.validate(rawToken).ifPresent(validated -> {
                    request.setAttribute(FixnaSessionCookieService.VALIDATED_SESSION_ATTRIBUTE, validated);
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    validated.userId().toString(), null,
                                    java.util.List.of(new SimpleGrantedAuthority("ROLE_USER"))));
                });
            }
        }
        chain.doFilter(request, response);
    }
}

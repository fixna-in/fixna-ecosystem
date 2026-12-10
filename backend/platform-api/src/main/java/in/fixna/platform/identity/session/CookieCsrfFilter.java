package in.fixna.platform.identity.session;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import in.fixna.platform.common.config.CorsProperties;
import in.fixna.platform.common.web.ApiError;
import in.fixna.platform.common.web.RequestIdFilter;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;

/**
 * CSRF protection for cookie-authenticated state-changing requests.
 *
 * <p>Bearer-token requests are CSRF-immune (custom header, not ambient
 * credentials) and pass through untouched. When authentication came from
 * the {@code FIXNA_SESSION} cookie, every mutating method (POST/PUT/PATCH/
 * DELETE) must carry an {@code Origin} (or {@code Referer} fallback) that
 * exactly matches the configured trusted-origin allowlist
 * ({@code FIXNA_CORS_ALLOWED_ORIGINS}). Cross-site form posts send an
 * attacker {@code Origin} and are rejected with the standard error envelope
 * (403 {@code CSRF_VALIDATION_FAILED}).
 *
 * <p>The check is deliberately not applied to the public auth-entry
 * endpoints (login/signup/google) — those are pre-authentication and are
 * rate-limited instead; {@code SameSite=Lax} plus the Origin check on all
 * authenticated mutations covers the cookie session surface.
 */
@Component
@RequiredArgsConstructor
public class CookieCsrfFilter extends OncePerRequestFilter {

    private static final Set<String> MUTATING = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final Set<String> PRE_AUTH_SUFFIXES = Set.of("/auth/login", "/auth/signup", "/auth/google");

    private final CorsProperties corsProperties;
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Value("${fixna.security.session.enforce-origin-check:true}")
    private boolean enforceOriginCheck = true;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod() == null ? "" : request.getMethod().toUpperCase(Locale.ROOT);
        if (!MUTATING.contains(method)) {
            return true;
        }
        if (request.getAttribute(FixnaSessionCookieService.VALIDATED_SESSION_ATTRIBUTE) == null) {
            return true; // Bearer-authenticated or anonymous — not cookie CSRF surface.
        }
        String path = request.getRequestURI();
        for (String suffix : PRE_AUTH_SUFFIXES) {
            if (path.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!enforceOriginCheck || isTrustedOrigin(request)) {
            chain.doFilter(request, response);
            return;
        }
        ApiError error = new ApiError(
                java.time.OffsetDateTime.now(), 403, "CSRF_VALIDATION_FAILED",
                "Cross-origin request rejected", request.getRequestURI(),
                MDC.get(RequestIdFilter.REQUEST_ID_ATTRIBUTE));
        response.setStatus(403);
        response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(), error);
    }

    /** True when Origin (or Referer fallback) is on the exact-origin allowlist. */
    boolean isTrustedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin == null || origin.isBlank()) {
            origin = request.getHeader("Referer");
        }
        if (origin == null || origin.isBlank()) {
            return false;
        }
        String normalized = normalizeOrigin(origin);
        if (normalized == null) {
            return false;
        }
        return corsProperties.allowedOrigins().stream()
                .map(CookieCsrfFilter::normalizeOrigin)
                .anyMatch(normalized::equals);
    }

    /** scheme://host[:port] lower-cased, trailing slash stripped; null if unparsable. */
    static String normalizeOrigin(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            URI uri = URI.create(raw.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null) {
                return null;
            }
            StringBuilder sb = new StringBuilder()
                    .append(scheme.toLowerCase(Locale.ROOT)).append("://")
                    .append(host.toLowerCase(Locale.ROOT));
            if (uri.getPort() >= 0) {
                sb.append(':').append(uri.getPort());
            }
            return sb.toString();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /** Exposed for tests / ops diagnostics. */
    List<String> trustedOrigins() {
        return corsProperties.allowedOrigins();
    }
}

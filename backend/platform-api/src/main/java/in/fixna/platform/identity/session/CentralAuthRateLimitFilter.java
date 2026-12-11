package in.fixna.platform.identity.session;

import java.io.IOException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import in.fixna.platform.common.web.ApiError;
import in.fixna.platform.common.web.RateLimiter;
import in.fixna.platform.common.web.RequestIdFilter;

/**
 * Brute-force guard for the central identity surface
 * ({@code /api/v1/platform/auth/**}): per IP + route fixed window (60s)
 * over the shared {@link RateLimiter}; on exhaustion 429 with the standard
 * {@link ApiError} envelope ({@code RATE_LIMIT_EXCEEDED}) + Retry-After.
 * Credential-entry endpoints (login/signup/google/legacy twins) are always
 * limited; authenticated mutations (logout/logout-all/sessions/revoke)
 * limited to curb session churn; reads (me/sessions) stay unlimited.
 * X-Forwarded-For is honored behind the platform's trusted reverse proxy;
 * limiting is mitigation, not the credential control. Registered in
 * SecurityConfig after RequestIdFilter, before JwtAuthenticationFilter.
 */
@Component
public class CentralAuthRateLimitFilter extends OncePerRequestFilter {

    private static final Logger RATE_LOG = LoggerFactory.getLogger("fixna.ratelimit");
    private static final String AUTH_PREFIX = "/api/v1/platform/auth/";
    private static final Set<String> CREDENTIAL_PATHS = Set.of(
            AUTH_PREFIX + "login", AUTH_PREFIX + "signup", AUTH_PREFIX + "google",
            AUTH_PREFIX + "legacy/signup", AUTH_PREFIX + "platform/login");
    private static final Set<String> MUTATION_PATHS = Set.of(
            AUTH_PREFIX + "logout", AUTH_PREFIX + "logout-all", AUTH_PREFIX + "sessions/revoke");
    private static final Set<String> MUTATING_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final RateLimiter limiter;
    private final ObjectMapper mapper;

    @Autowired
    public CentralAuthRateLimitFilter(
            @Value("${fixna.security.rate-limit.per-ip-per-minute:100}") int perIpPerMinute) {
        this.limiter = new RateLimiter(perIpPerMinute, Duration.ofMinutes(1));
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    // Package-visible seam for unit tests (custom quota).
    CentralAuthRateLimitFilter(RateLimiter limiter) {
        this.limiter = limiter;
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null || !uri.startsWith(AUTH_PREFIX)) {
            return true;
        }
        if (CREDENTIAL_PATHS.contains(uri)) {
            return false;
        }
        String method = request.getMethod() == null ? "" : request.getMethod().toUpperCase(Locale.ROOT);
        return !(MUTATION_PATHS.contains(uri) && MUTATING_METHODS.contains(method));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String key = clientIp(request) + "|" + request.getRequestURI();
        if (!limiter.tryAcquire(key)) {
            long retryAfter = limiter.retryAfterSeconds(key);
            RATE_LOG.warn("Rate limit exceeded route={} retryAfter={}s", request.getRequestURI(), retryAfter);
            ApiError error = new ApiError(
                    OffsetDateTime.now(), HttpStatus.TOO_MANY_REQUESTS.value(),
                    "RATE_LIMIT_EXCEEDED", "Too many requests — please retry later",
                    request.getRequestURI(), MDC.get(RequestIdFilter.REQUEST_ID_ATTRIBUTE));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            mapper.writeValue(response.getOutputStream(), error);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String first = forwarded.split(",", 2)[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        String remote = request.getRemoteAddr();
        return remote == null ? "unknown" : remote;
    }
}

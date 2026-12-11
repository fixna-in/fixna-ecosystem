package in.fixna.platform.identity.session;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Writes/clears/reads the central {@code FIXNA_SESSION} cookie.
 *
 * <p>Production attributes: {@code HttpOnly; Secure; SameSite=Lax;
 * Domain=.fixna.in; Path=/} so one login is shared across trusted Fixna
 * subdomains ({@code fixna.in}, {@code localboost.fixna.in}, ...) while
 * remaining invisible to frontend JavaScript. Local development uses a
 * host-scoped cookie on {@code localhost} (empty domain, Secure off by
 * default profile override).
 *
 * <p>Clearing uses the <em>exact</em> attributes of issuance (name, path,
 * domain, secure, httpOnly, sameSite) with {@code Max-Age=0}; server-side
 * revocation in {@link SessionService} remains the source of truth, so a
 * retained copy of the old cookie still fails validation.
 */
@Service
public class FixnaSessionCookieService {

    /** Request attribute carrying the validated central session. */
    public static final String VALIDATED_SESSION_ATTRIBUTE =
            FixnaSessionCookieService.class.getName() + ".VALIDATED_SESSION";

    private final SessionProperties properties;

    public FixnaSessionCookieService(SessionProperties properties) {
        this.properties = properties;
    }

    /** Issues the session cookie for a freshly created raw token. */
    public void issue(HttpServletResponse response, String rawToken) {
        ResponseCookie cookie = baseBuilder(rawToken)
                .maxAge(properties.absoluteTimeout())
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** Clears the cookie with the exact issuance attributes (Max-Age=0). */
    public void clear(HttpServletResponse response) {
        ResponseCookie cookie = baseBuilder("")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** Reads the raw FIXNA_SESSION value from the request, if present. */
    public String readRawToken(HttpServletRequest request) {
        if (request == null || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (properties.cookieName().equals(cookie.getName())
                    && StringUtils.hasText(cookie.getValue())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private ResponseCookie.ResponseCookieBuilder baseBuilder(String value) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie
                .from(properties.cookieName(), value == null ? "" : value)
                .path("/")
                .httpOnly(properties.cookieHttpOnly())
                .secure(properties.cookieSecure())
                .sameSite(properties.cookieSameSite());
        if (StringUtils.hasText(properties.cookieDomain())) {
            builder.domain(properties.cookieDomain());
        }
        return builder;
    }
}

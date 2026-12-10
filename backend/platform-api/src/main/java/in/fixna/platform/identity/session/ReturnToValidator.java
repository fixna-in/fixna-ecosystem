package in.fixna.platform.identity.session;

import java.net.URI;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Validates post-login {@code returnTo} destinations against the trusted
 * Fixna origin allowlist.
 *
 * <p>Rules (fail closed to {@code /}):
 * <ul>
 *   <li>Relative paths starting with a single {@code /} (not {@code //}) are
 *       allowed verbatim.</li>
 *   <li>Absolute URLs must be HTTPS (or HTTP on localhost for dev) with a
 *       host that is {@code fixna.in} or a subdomain of it, or a host listed
 *       in {@code fixna.security.cors.allowed-origins}.</li>
 *   <li>Anything else — external hosts, scheme-relative URLs, backslash
 *       tricks, control characters — collapses to {@code /}.</li>
 * </ul>
 * This is the open-redirect guard for the central login page.
 */
@Service
public class ReturnToValidator {

    private final List<String> allowedOrigins;

    public ReturnToValidator(@Value("${fixna.security.cors.allowed-origins:}") List<String> corsOrigins) {
        this.allowedOrigins = corsOrigins == null ? List.of() : List.copyOf(corsOrigins);
    }

    /** Returns a safe destination; unsafe input collapses to {@code "/"}. */
    public String validate(String returnTo) {
        if (!StringUtils.hasText(returnTo)) {
            return "/";
        }
        String candidate = returnTo.trim();
        if (candidate.contains("\n") || candidate.contains("\r") || candidate.contains("\\")) {
            return "/";
        }
        if (candidate.startsWith("/") && !candidate.startsWith("//")) {
            return candidate;
        }
        URI uri;
        try {
            uri = URI.create(candidate);
        } catch (IllegalArgumentException ex) {
            return "/";
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (host.isEmpty()) {
            return "/";
        }
        boolean localhost = host.equals("localhost") || host.equals("127.0.0.1");
        boolean schemeOk = "https".equals(scheme) || (localhost && "http".equals(scheme));
        if (!schemeOk) {
            return "/";
        }
        if (isTrustedFixnaHost(host) || isAllowlistedOrigin(scheme, host, uri.getPort())) {
            StringBuilder sb = new StringBuilder().append(scheme).append("://").append(host);
            if (uri.getPort() >= 0) {
                sb.append(':').append(uri.getPort());
            }
            if (uri.getRawPath() != null && !uri.getRawPath().isEmpty()) {
                sb.append(uri.getRawPath());
            }
            if (uri.getRawQuery() != null) {
                sb.append('?').append(uri.getRawQuery());
            }
            return sb.toString();
        }
        return "/";
    }

    static boolean isTrustedFixnaHost(String host) {
        return host.equals("fixna.in") || host.endsWith(".fixna.in");
    }

    private boolean isAllowlistedOrigin(String scheme, String host, int port) {
        String origin = scheme + "://" + host + (port >= 0 ? ":" + port : "");
        for (String allowed : allowedOrigins) {
            if (allowed != null && origin.equalsIgnoreCase(allowed.trim().replaceAll("/+$", ""))) {
                return true;
            }
        }
        return false;
    }
}

package in.fixna.platform.identity.session;

import java.io.IOException;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import in.fixna.platform.common.web.FixnaException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

/**
 * Verifies Google ID tokens (from the existing Google OAuth application in
 * the frontends) against Google's public JWKS.
 *
 * <p>Uses only the JDK + JJWT already on the classpath — no new dependency
 * and no new OAuth application. Validation: RS256 signature via Google JWKS,
 * issuer check, audience equals the configured client id, expiry (JJWT),
 * and a stable {@code sub} claim mapping to {@code platform.users.google_id}.
 */
@Service
@Slf4j
public class GoogleTokenVerifier {

    public record GoogleIdentity(String sub, String email, String name) {}

    private static final String JWKS_URL = "https://www.googleapis.com/oauth2/v3/certs";
    private static final long KEY_CACHE_TTL_MS = Duration.ofHours(1).toMillis();

    private final String clientId;
    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, CachedKey> keyCache = new ConcurrentHashMap<>();

    private record CachedKey(PublicKey key, long fetchedAtMillis) {}

    public GoogleTokenVerifier(@Value("${fixna.google.client-id:${GOOGLE_CLIENT_ID:}}") String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public boolean isConfigured() {
        return StringUtils.hasText(clientId);
    }

    /**
     * Verifies an ID token and returns the Google identity.
     *
     * @throws FixnaException (401 {@code GOOGLE_AUTH_FAILED}) on any failure —
     *                        fail closed, never leaks provider internals.
     */
    public GoogleIdentity verify(String idToken) {
        if (!isConfigured()) {
            throw new FixnaException("GOOGLE_AUTH_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE,
                    "Google sign-in is not configured on this environment.");
        }
        if (!StringUtils.hasText(idToken)) {
            throw new FixnaException("GOOGLE_AUTH_FAILED", HttpStatus.UNAUTHORIZED, "Google sign-in failed.");
        }
        try {
            PublicKey key = resolveKey(extractKid(idToken));
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(idToken).getPayload();
            String issuer = claims.getIssuer();
            if (!"accounts.google.com".equals(issuer) && !"https://accounts.google.com".equals(issuer)) {
                throw new IllegalArgumentException("unexpected issuer");
            }
            String audience = claims.getAudience() == null ? null
                    : claims.getAudience().stream().findFirst().orElse(null);
            if (!clientId.equals(audience)) {
                throw new IllegalArgumentException("audience mismatch");
            }
            String sub = claims.getSubject();
            String email = claims.get("email", String.class);
            String name = claims.get("name", String.class);
            if (!StringUtils.hasText(sub) || !StringUtils.hasText(email)) {
                throw new IllegalArgumentException("missing sub/email");
            }
            return new GoogleIdentity(sub, email, StringUtils.hasText(name) ? name : email);
        } catch (FixnaException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.warn("google_id_token_verification_failed reason={}", ex.getClass().getSimpleName());
            throw new FixnaException("GOOGLE_AUTH_FAILED", HttpStatus.UNAUTHORIZED, "Google sign-in failed.", ex);
        }
    }

    private String extractKid(String idToken) {
        String[] parts = idToken.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("malformed token");
        }
        try {
            String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            Map<String, Object> header = mapper.readValue(headerJson, new TypeReference<>() {});
            Object kid = header.get("kid");
            if (kid == null) {
                throw new IllegalArgumentException("missing kid");
            }
            return kid.toString();
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException("malformed token header", ex);
        }
    }

    private PublicKey resolveKey(String kid) {
        long now = System.currentTimeMillis();
        CachedKey cached = keyCache.get(kid);
        if (cached != null && now - cached.fetchedAtMillis < KEY_CACHE_TTL_MS) {
            return cached.key();
        }
        PublicKey fresh = fetchKey(kid);
        keyCache.put(kid, new CachedKey(fresh, now));
        return fresh;
    }

    private PublicKey fetchKey(String kid) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(JWKS_URL))
                    .timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("JWKS fetch failed");
            }
            Map<String, Object> jwks = mapper.readValue(response.body(), new TypeReference<>() {});
            Object keysObj = jwks.get("keys");
            if (keysObj instanceof List<?> keys) {
                for (Object item : keys) {
                    if (item instanceof Map<?, ?> jwk && kid.equals(String.valueOf(jwk.get("kid")))) {
                        return toPublicKey(jwk);
                    }
                }
            }
            throw new IllegalArgumentException("unknown kid");
        } catch (IOException ex) {
            throw new IllegalStateException("Google JWKS unavailable", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Google JWKS unavailable", ex);
        }
    }

    private PublicKey toPublicKey(Map<?, ?> jwk) {
        String n = String.valueOf(jwk.get("n"));
        String e = String.valueOf(jwk.get("e"));
        BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode(n));
        BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(e));
        try {
            RSAPublicKey rsa = (RSAPublicKey) KeyFactory.getInstance("RSA")
                    .generatePublic(new RSAPublicKeySpec(modulus, exponent));
            // JJWT: plain java.security.PublicKey is accepted directly by
            // verifyWith(...) (Keys.publicKeyFor only wraps SecretKeySpec).
            return rsa;
        } catch (Exception ex) {
            throw new IllegalStateException("invalid Google public key", ex);
        }
    }
}

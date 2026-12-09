package in.fixna.platform.identity.auth;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;

/**
 * Issues/verifies platform access tokens. The {@code product} claim records
 * which product the token was issued for; module authorization still checks
 * membership per product — a platform token alone grants no product access.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties properties;

    public String issueAccessToken(UUID userId, String email, String product) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("product", product)
                .claim("jti", UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + properties.accessTtl().toMillis()))
                .signWith(signingKey())
                .compact();
    }

    public boolean isValid(String token) {
        try {
            Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(token);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public UUID userIdOf(String token) {
        return UUID.fromString(
                Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(token).getPayload().getSubject());
    }

    // --- Product-module compatibility (hospitality auth issued tenant-scoped
    // tokens with a `tid` claim; existing hospitality clients expect that
    // shape. New modules should prefer issueAccessToken(userId, email, product).)

    public String issueAccessToken(UUID userId, UUID tenantId) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("tid", tenantId.toString())
                .claim("jti", UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + properties.accessTtl().toMillis()))
                .signWith(signingKey())
                .compact();
    }

    public String issueRefreshToken(UUID userId, UUID tenantId) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("tid", tenantId.toString())
                .claim("type", "refresh")
                .claim("jti", UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + properties.refreshTtl().toMillis()))
                .signWith(signingKey())
                .compact();
    }

    public record VerifiedToken(UUID userId, UUID tenantId, String role) {}

    /**
     * Verifies a token and extracts claims (website-audit / invoice-assistant compatibility).
     */
    public VerifiedToken verify(String token, String expectedType) {
        var claims = Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(token).getPayload();
        UUID uId = UUID.fromString(claims.getSubject());
        String tIdStr = claims.get("tenantId", String.class);
        UUID tId = tIdStr != null ? UUID.fromString(tIdStr) : null;
        String role = claims.get("role", String.class);
        if (role == null) {
            role = claims.get("clientScope", String.class);
        }
        return new VerifiedToken(uId, tId, role);
    }

    public JwtProperties getProps() {
        return properties;
    }

    public JwtProperties properties() {
        return properties;
    }

    public String issueAccessToken(UUID userId, UUID tenantId, String role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("tenantId", tenantId.toString())
                .claim("role", role)
                .claim("jti", UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + properties.accessTtl().toMillis()))
                .signWith(signingKey())
                .compact();
    }

    public String issueRefreshToken(UUID userId, UUID tenantId, String clientScope) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("tenantId", tenantId.toString())
                .claim("clientScope", clientScope)
                .claim("type", "refresh")
                .claim("jti", UUID.randomUUID().toString())
                .issuedAt(new Date(now))
                .expiration(new Date(now + properties.refreshTtl().toMillis()))
                .signWith(signingKey())
                .compact();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }
}

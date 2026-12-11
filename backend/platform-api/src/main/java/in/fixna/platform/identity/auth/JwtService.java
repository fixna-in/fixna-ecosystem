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

    // NOTE: the hospitality `tid`-claim overloads that used to live here were
    // removed in CENTRAL_AUTH_PROGRESS.md Chunk 2. The website-audit /
    // invoice-assistant 3-arg tenant+role overloads (issueAccessToken /
    // issueRefreshToken(userId, tenantId, role) + verify) were removed in
    // Chunk 4 — those modules are fully-central now, so no module token shape
    // remains for either product. Any future module must use the central
    // (userId, email, product) shape above.

    public JwtProperties getProps() {
        return properties;
    }

    public JwtProperties properties() {
        return properties;
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }
}

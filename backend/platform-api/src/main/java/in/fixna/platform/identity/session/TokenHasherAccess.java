package in.fixna.platform.identity.session;

/**
 * Public seam over {@link TokenHasher} for the invitation service (same
 * hashing policy as sessions: SHA-256 hex at rest, 256-bit raw tokens).
 */
public final class TokenHasherAccess {

    private TokenHasherAccess() {}

    public static String generate() {
        return TokenHasher.generate();
    }

    public static String hash(String rawToken) {
        return TokenHasher.hash(rawToken);
    }
}

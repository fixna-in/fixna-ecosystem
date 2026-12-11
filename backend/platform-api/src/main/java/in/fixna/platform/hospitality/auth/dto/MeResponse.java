package in.fixna.platform.hospitality.auth.dto;

import java.util.UUID;

/**
 * Profile for the authenticated central session, returned by
 * {@code GET /api/v1/hospitality/me} so the web client can restore user
 * state after a reload. Ids are CENTRAL platform ids (fully-central auth,
 * CENTRAL_AUTH_PROGRESS.md Chunk 2); the hospitality web now primarily
 * consumes the central {@code /api/v1/platform/auth/me} response directly.
 */
public record MeResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        UUID tenantId,
        String role) {
}

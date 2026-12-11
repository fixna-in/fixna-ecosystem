package in.fixna.platform.localboost.tenant.dto;

import java.util.UUID;

import in.fixna.platform.identity.model.CentralTenantMembership;

/**
 * Membership response (fully-central auth, CENTRAL_AUTH_PROGRESS.md Chunk 5).
 * {@code role} is the member's highest central LOCALBOOST role
 * ({@code OWNER/ADMIN/MANAGER/MEMBER/VIEWER}), or null when the membership
 * holds no LOCALBOOST role assignment. Email is resolved by the service
 * layer from central {@code platform.users}.
 */
public record MembershipResponse(UUID userId, String email, String role) {

    public static MembershipResponse of(CentralTenantMembership membership, String email, String role) {
        return new MembershipResponse(membership.getUserId(), email, role);
    }
}

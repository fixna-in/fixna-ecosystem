package in.fixna.platform.identity.service;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.model.CentralTenantInvitation;
import in.fixna.platform.identity.model.CentralTenantMembership;
import in.fixna.platform.identity.model.CentralTenantMembershipRole;
import in.fixna.platform.identity.repository.CentralTenantInvitationRepository;
import in.fixna.platform.identity.session.TokenHasherAccess;

/**
 * Secure tenant invitations: high-entropy token, SHA-256 at rest, expiring,
 * single-use. Accepting (as the invited email's authenticated user) creates
 * the membership + product role in the same transaction and flips the
 * invitation to ACCEPTED so it can never be replayed. Delivery (email) uses
 * the inviting product's existing notification channel; the raw token is
 * returned to the caller exactly once from {@link #createInvitation}.
 */
@Service
public class InvitationService {

    private final CentralTenantInvitationRepository invitations;
    private final CentralAccessService access;
    private final TenantService tenantService;
    private final SecurityAuditService audit;

    public InvitationService(CentralTenantInvitationRepository invitations,
            CentralAccessService access, TenantService tenantService, SecurityAuditService audit) {
        this.invitations = invitations;
        this.access = access;
        this.tenantService = tenantService;
        this.audit = audit;
    }

    /** Raw-token carrier returned once at creation; only the hash persists. */
    public record CreatedInvitation(CentralTenantInvitation invitation, String rawToken) {}

    @Transactional
    public CreatedInvitation createInvitation(UUID tenantId, String productCode, String invitedEmail,
            String roleCode, UUID invitedByUserId) {
        access.requireTenant(tenantId);
        CentralProduct product = productCode == null || productCode.isBlank()
                ? null : access.requireProduct(productCode);
        String role = normalizeRole(roleCode);
        String rawToken = TokenHasherAccess.generate();
        CentralTenantInvitation invitation = invitations.save(CentralTenantInvitation.builder()
                .tenantId(tenantId)
                .productId(product == null ? null : product.getId())
                .invitedEmail(invitedEmail.trim().toLowerCase(Locale.ROOT))
                .tokenHash(TokenHasherAccess.hash(rawToken))
                .roleCode(role)
                .invitationStatus(CentralTenantInvitation.STATUS_PENDING)
                .expiresAt(OffsetDateTime.now().plusDays(7))
                .invitedBy(invitedByUserId)
                .build());
        audit.record("TENANT_INVITATION_CREATED", invitedByUserId, tenantId,
                product == null ? null : product.getProductCode());
        return new CreatedInvitation(invitation, rawToken);
    }

    /**
     * Accepts an invitation as the authenticated user. Fails closed (410/403)
     * for expired, reused, revoked, or email-mismatched tokens.
     */
    @Transactional
    public CentralTenantMembership acceptInvitation(String rawToken, UUID acceptingUserId, String acceptingEmail) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new FixnaException("INVITATION_INVALID", HttpStatus.BAD_REQUEST, "Invitation token is required.");
        }
        CentralTenantInvitation invitation = invitations.findByTokenHash(TokenHasherAccess.hash(rawToken))
                .orElseThrow(() -> new FixnaException("INVITATION_INVALID", HttpStatus.NOT_FOUND,
                        "Invitation not found."));
        OffsetDateTime now = OffsetDateTime.now();
        if (CentralTenantInvitation.STATUS_ACCEPTED.equals(invitation.getInvitationStatus())) {
            throw new FixnaException("INVITATION_ALREADY_USED", HttpStatus.GONE,
                    "This invitation has already been accepted.");
        }
        if (CentralTenantInvitation.STATUS_REVOKED.equals(invitation.getInvitationStatus())) {
            throw new FixnaException("INVITATION_REVOKED", HttpStatus.GONE, "This invitation was revoked.");
        }
        if (invitation.getExpiresAt() != null && invitation.getExpiresAt().isBefore(now)) {
            invitation.setInvitationStatus(CentralTenantInvitation.STATUS_EXPIRED);
            invitations.save(invitation);
            throw new FixnaException("INVITATION_EXPIRED", HttpStatus.GONE, "This invitation has expired.");
        }
        if (acceptingEmail != null && !invitation.getInvitedEmail().equalsIgnoreCase(acceptingEmail.trim())) {
            throw new FixnaException("INVITATION_EMAIL_MISMATCH", HttpStatus.FORBIDDEN,
                    "This invitation was issued to a different email address.");
        }
        String productCode = invitation.getProductId() == null ? null
                : access.requireProductById(invitation.getProductId()).getProductCode();
        CentralTenantMembership membership = tenantService.ensureMembership(
                invitation.getTenantId(), acceptingUserId, productCode, invitation.getRoleCode());
        invitation.setInvitationStatus(CentralTenantInvitation.STATUS_ACCEPTED);
        invitation.setAcceptedAt(now);
        invitation.setAcceptedByUserId(acceptingUserId);
        invitations.save(invitation);
        audit.record("TENANT_INVITATION_ACCEPTED", acceptingUserId, invitation.getTenantId(), productCode);
        return membership;
    }

    @Transactional
    public void revokeInvitation(UUID invitationId, UUID actorUserId) {
        CentralTenantInvitation invitation = invitations.findById(invitationId)
                .orElseThrow(() -> new FixnaException("INVITATION_INVALID", HttpStatus.NOT_FOUND,
                        "Invitation not found."));
        invitation.setInvitationStatus(CentralTenantInvitation.STATUS_REVOKED);
        invitations.save(invitation);
        audit.record("TENANT_INVITATION_REVOKED", actorUserId, invitation.getTenantId(), null);
    }

    private String normalizeRole(String roleCode) {
        String role = roleCode == null || roleCode.isBlank()
                ? CentralTenantMembershipRole.ROLE_MEMBER : roleCode.trim().toUpperCase(Locale.ROOT);
        if (!CentralAccessService.isKnownRole(role)) {
            throw new FixnaException("INVALID_ROLE", HttpStatus.BAD_REQUEST, "Unknown role: " + roleCode);
        }
        return role;
    }
}

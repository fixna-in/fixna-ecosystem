package in.fixna.platform.identity.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralTenantInvitation;

public interface CentralTenantInvitationRepository extends JpaRepository<CentralTenantInvitation, UUID> {

    Optional<CentralTenantInvitation> findByTokenHash(String tokenHash);

    List<CentralTenantInvitation> findByTenantId(UUID tenantId);

    List<CentralTenantInvitation> findByInvitedEmail(String invitedEmail);

    List<CentralTenantInvitation> findByInvitedEmailAndProductIdAndInvitationStatus(
            String invitedEmail, UUID productId, String invitationStatus);
}

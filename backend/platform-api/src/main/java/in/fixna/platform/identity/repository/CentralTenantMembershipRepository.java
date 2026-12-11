package in.fixna.platform.identity.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralTenantMembership;

public interface CentralTenantMembershipRepository extends JpaRepository<CentralTenantMembership, UUID> {

    Optional<CentralTenantMembership> findByTenantIdAndUserId(UUID tenantId, UUID userId);

    List<CentralTenantMembership> findByUserId(UUID userId);

    List<CentralTenantMembership> findByUserIdAndStatus(UUID userId, String status);

    List<CentralTenantMembership> findByTenantId(UUID tenantId);
}

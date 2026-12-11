package in.fixna.platform.identity.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralTenantMembershipRole;

public interface CentralTenantMembershipRoleRepository
        extends JpaRepository<CentralTenantMembershipRole, UUID> {

    List<CentralTenantMembershipRole> findByMembershipId(UUID membershipId);

    List<CentralTenantMembershipRole> findByMembershipIdAndProductId(UUID membershipId, UUID productId);

    Optional<CentralTenantMembershipRole> findByMembershipIdAndProductIdAndRoleCode(
            UUID membershipId, UUID productId, String roleCode);
}

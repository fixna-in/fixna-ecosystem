package in.fixna.platform.identity.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralTenantProductEntitlement;

public interface CentralTenantProductEntitlementRepository
        extends JpaRepository<CentralTenantProductEntitlement, UUID> {

    Optional<CentralTenantProductEntitlement> findByTenantIdAndProductId(UUID tenantId, UUID productId);

    List<CentralTenantProductEntitlement> findByTenantId(UUID tenantId);
}

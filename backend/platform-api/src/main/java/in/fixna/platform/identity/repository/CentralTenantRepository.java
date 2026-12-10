package in.fixna.platform.identity.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralTenant;

public interface CentralTenantRepository extends JpaRepository<CentralTenant, UUID> {

    Optional<CentralTenant> findByTenantCode(String tenantCode);

    boolean existsByTenantCode(String tenantCode);
}

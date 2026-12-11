package in.fixna.platform.identity.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralProduct;

public interface CentralProductRepository extends JpaRepository<CentralProduct, UUID> {

    Optional<CentralProduct> findByProductCode(String productCode);

    List<CentralProduct> findByStatusOrderBySortOrderAscProductCodeAsc(String status);
}

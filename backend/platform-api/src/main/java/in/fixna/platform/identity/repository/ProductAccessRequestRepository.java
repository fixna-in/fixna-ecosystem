package in.fixna.platform.identity.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.ProductAccessRequest;

public interface ProductAccessRequestRepository extends JpaRepository<ProductAccessRequest, UUID> {

    List<ProductAccessRequest> findByUserIdAndProductIdAndStatusInOrderByCreatedAtDesc(
            UUID userId, UUID productId, List<String> statuses);

    List<ProductAccessRequest> findByUserIdAndProductIdOrderByCreatedAtDesc(UUID userId, UUID productId);
}

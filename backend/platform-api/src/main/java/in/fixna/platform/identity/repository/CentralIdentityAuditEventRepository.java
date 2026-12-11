package in.fixna.platform.identity.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import in.fixna.platform.identity.model.CentralIdentityAuditEvent;

public interface CentralIdentityAuditEventRepository extends JpaRepository<CentralIdentityAuditEvent, UUID> {
}

package in.fixna.platform.websiteaudit.ai;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AiUsageLogRepository extends JpaRepository<AiUsageLog, UUID> {}
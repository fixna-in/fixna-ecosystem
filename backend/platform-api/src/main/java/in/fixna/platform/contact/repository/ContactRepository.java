package in.fixna.platform.contact.repository;

import in.fixna.platform.contact.model.ContactMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public interface ContactRepository extends JpaRepository<ContactMessage, UUID> {
}

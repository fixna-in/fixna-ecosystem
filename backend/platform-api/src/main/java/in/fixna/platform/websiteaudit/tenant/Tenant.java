package in.fixna.platform.websiteaudit.tenant;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity(name = "WebsiteauditTenant")
@Table(name = "tenants", schema = "websiteaudit")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Tenant {

    @Id
    private UUID id;
    private String name;
    private String tenantType;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

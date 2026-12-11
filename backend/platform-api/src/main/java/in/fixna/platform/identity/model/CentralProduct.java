package in.fixna.platform.identity.model;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Product registry row ({@code platform.products}). Well-known codes:
 * {@code LOCALBOOST}, {@code CONSULTING}, {@code HOSPITALITY},
 * {@code WEBSITE_AUDIT}, {@code INVOICE_ASSISTANT}, {@code PLATFORM}.
 * New products are registry rows — no schema change required.
 */
@Entity(name = "CentralProduct")
@Table(name = "products", schema = "platform")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CentralProduct {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DISABLED = "DISABLED";

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "product_code", nullable = false, unique = true, length = 64)
    private String productCode;

    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(nullable = false, length = 20)
    private String status;

    // Discovery-safe display metadata (platform V6). Served by the public
    // product-discovery endpoints; never carries tenant or user data.
    @Column(length = 320)
    private String tagline;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "status_note", length = 500)
    private String statusNote;

    @Column(name = "product_url", length = 512)
    private String productUrl;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null || status.isBlank()) {
            status = STATUS_ACTIVE;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

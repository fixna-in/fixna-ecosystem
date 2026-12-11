package in.fixna.platform.hospitality.config;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import in.fixna.platform.identity.repository.UserRepository;

/**
 * Seeds a deterministic local test identity when running with the 'local'
 * profile. Runs after Flyway migrations complete. Idempotent: skips if the
 * fixture email already exists in the CENTRAL identity store.
 *
 * <p>Fully-central auth (CENTRAL_AUTH_PROGRESS.md Chunk 2): Hospitality has
 * no module identity anymore, so the fixture is a CENTRAL user
 * ({@code platform.users}) + central tenant + ACTIVE membership + HOSPITALITY
 * entitlement + OWNER role — exactly what {@code CentralProductContextFilter}
 * resolves per request. Login locally with the same demo credentials:
 * {@code owner@example.com} / {@code test-password-123}.
 *
 * <p>Opt-in via {@code fixna.test-data.enabled=true} and fail-soft: a seeding
 * failure (e.g. missing grants on a dev database) is logged, never allowed to
 * abort application startup. Demo-data note: this fixture lives in the
 * {@code platform} schema tables (not the {@code hospitality} schema) which is
 * intentional under fully-central auth — the cross-schema restriction in the
 * ecosystem guide applies to product data access, not to this identity seed.
 */
@Configuration
@Profile("local")
@ConditionalOnProperty(name = "fixna.test-data.enabled", havingValue = "true")
public class LocalTestDataSeeder {

    private static final Logger LOG = LoggerFactory.getLogger(LocalTestDataSeeder.class);

    static final String DEMO_EMAIL = "owner@example.com";

    @Bean
    CommandLineRunner seedLocalTestData(
            UserRepository centralUsers,
            JdbcTemplate jdbc,
            PasswordEncoder encoder) {
        return args -> {
          try {
            if (centralUsers.findByEmail(DEMO_EMAIL).isPresent()
                    || jdbc.queryForObject(
                            "SELECT EXISTS (SELECT 1 FROM platform.users WHERE email = ?)",
                            Boolean.class, DEMO_EMAIL)) {
                return; // already seeded
            }
            String passwordHash = encoder.encode("test-password-123");
            UUID userId = UUID.randomUUID();
            UUID tenantId = UUID.randomUUID();
            UUID membershipId = UUID.randomUUID();
            jdbc.update("""
                    WITH new_user AS (
                        INSERT INTO platform.users (id, name, email, password_hash)
                        VALUES (?, 'Test Owner', ?, ?)
                        ON CONFLICT (email) DO NOTHING
                        RETURNING id
                    ), new_tenant AS (
                        INSERT INTO platform.tenants (id, tenant_code, tenant_name, status, created_by)
                        SELECT ?, 'fixna-demo-hospitality', 'Fixna Demo Hospitality', 'ACTIVE', id
                        FROM new_user
                        ON CONFLICT (tenant_code) DO NOTHING
                        RETURNING id
                    ), new_membership AS (
                        INSERT INTO platform.tenant_memberships (id, tenant_id, user_id, status)
                        SELECT ?, (SELECT id FROM new_tenant), (SELECT id FROM new_user), 'ACTIVE'
                        ON CONFLICT (tenant_id, user_id) DO NOTHING
                        RETURNING id
                    ), new_entitlement AS (
                        INSERT INTO platform.tenant_product_entitlements
                            (tenant_id, product_id, entitlement_status, effective_from)
                        SELECT (SELECT id FROM new_tenant), id, 'ACTIVE', now()
                        FROM platform.products WHERE product_code = 'HOSPITALITY'
                        ON CONFLICT (tenant_id, product_id) DO NOTHING
                        RETURNING id
                    )
                    INSERT INTO platform.tenant_membership_roles (membership_id, product_id, role_code)
                    SELECT (SELECT id FROM new_membership), id, 'OWNER'
                    FROM platform.products WHERE product_code = 'HOSPITALITY'
                    ON CONFLICT (membership_id, product_id, role_code) DO NOTHING
                    """, userId, DEMO_EMAIL, passwordHash, tenantId, membershipId);
          } catch (RuntimeException ex) {
            // Dev-only convenience: never let seeding abort boot (e.g. grants
            // not yet applied on a freshly provisioned database).
            LOG.warn("Local hospitality test-data seeding skipped: {}", ex.getMessage());
          }
        };
    }
}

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

import in.fixna.platform.tenant.MembershipRole;
import in.fixna.platform.hospitality.tenant.Tenant;
import in.fixna.platform.hospitality.tenant.TenantMembership;
import in.fixna.platform.hospitality.tenant.TenantMembershipRepository;
import in.fixna.platform.hospitality.tenant.TenantRepository;
import in.fixna.platform.hospitality.tenant.User;
import in.fixna.platform.hospitality.tenant.UserRepository;

/**
 * Seeds a deterministic local test tenant+owner when running with the 'local' profile.
 * Runs after Flyway migrations complete. Idempotent: skips if the fixture email exists.
 *
 * <p>Opt-in via {@code fixna.test-data.enabled=true} (matching the consulting /
 * localboost seeders) and fail-soft: a seeding failure (e.g. missing grants on
 * a dev database) is logged, never allowed to abort application startup.
 */
@Configuration
@Profile("local")
@ConditionalOnProperty(name = "fixna.test-data.enabled", havingValue = "true")
public class LocalTestDataSeeder {

    private static final Logger LOG = LoggerFactory.getLogger(LocalTestDataSeeder.class);

    @Bean
    CommandLineRunner seedLocalTestData(
            UserRepository users,
            TenantRepository tenants,
            TenantMembershipRepository memberships,
            JdbcTemplate jdbc,
            PasswordEncoder encoder) {
        return args -> {
          try {
            String email = "owner@example.com";
            if (users.existsByEmail(email)) {
                return; // already seeded
            }
            String passwordHash = encoder.encode("test-password-123");
            UUID tenantId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            jdbc.update("""
                    WITH new_user AS (
                        INSERT INTO hospitality.users (id, email, password_hash, first_name, last_name)
                        VALUES (?, ?, ?, 'Test', 'Owner')
                        ON CONFLICT (email) DO NOTHING
                        RETURNING id
                    ), new_tenant AS (
                        INSERT INTO hospitality.tenants (id, name, tenant_type)
                        VALUES (?, 'Fixna Demo Hospitality', 'HOSPITALITY')
                        RETURNING id
                    )
                    INSERT INTO hospitality.tenant_memberships (id, tenant_id, user_id, role)
                    VALUES (?, (SELECT id FROM new_tenant), (SELECT id FROM new_user), ?)
                    """, userId, email, passwordHash, tenantId, UUID.randomUUID(), MembershipRole.TENANT_OWNER.name());
          } catch (RuntimeException ex) {
            // Dev-only convenience: never let seeding abort boot (e.g. grants
            // not yet applied on a freshly provisioned database).
            LOG.warn("Local hospitality test-data seeding skipped: {}", ex.getMessage());
          }
        };
    }
}

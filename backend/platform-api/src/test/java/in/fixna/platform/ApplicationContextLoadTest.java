package in.fixna.platform;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.EnabledIfDockerAvailable;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Loads the full consolidated platform-api Spring context against a real
 * PostgreSQL (Testcontainers), mirroring the localboost-api /
 * consulting-api smoke tests that were excluded during migration.
 *
 * <p>This is the guard that would have caught the successive boot crashes
 * that shipped to production: duplicate JPA entity names (2026-12-09) and
 * ambiguous {@code AiProvider}/{@code AuditPublisher}/... beans
 * (2026-12-10) both fail during context refresh, before any request.
 * Runs in CI (where Docker is available); skipped locally without Docker.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfDockerAvailable
class ApplicationContextLoadTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("fixna")
                    .withUsername("fixna")
                    .withPassword("fixna");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void contextLoads() {
        // Spring fails fast during context refresh if any bean cannot be created.
    }
}

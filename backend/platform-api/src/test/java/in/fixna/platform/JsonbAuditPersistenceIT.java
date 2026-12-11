package in.fixna.platform;

import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.EnabledIfDockerAvailable;
import org.testcontainers.junit.jupiter.Testcontainers;

import in.fixna.platform.identity.model.CentralIdentityAuditEvent;
import in.fixna.platform.identity.repository.CentralIdentityAuditEventRepository;
import in.fixna.platform.identity.service.SecurityAuditService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Live regression test for the 2026-12-11 login outage: valid logins returned
 * HTTP 500 because the identity audit INSERT bound {@code detail} as VARCHAR
 * into a {@code jsonb} column ({@code column "detail" is of type jsonb but
 * expression is of type character varying}).
 *
 * <p>Persists {@code null} and non-null JSON text through the real audit
 * services/repositories against a Testcontainers PostgreSQL with all Flyway
 * migrations applied, for all three String→jsonb mappings
 * ({@code CentralIdentityAuditEvent.detail}, consulting + localboost
 * {@code AuditLog.metadata}). Runs in CI; skipped without Docker.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfDockerAvailable
class JsonbAuditPersistenceIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("platform_db")
                    .withUsername("fixna_user")
                    .withPassword("fixna_user");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired SecurityAuditService securityAudit;
    @Autowired CentralIdentityAuditEventRepository identityAuditEvents;
    @Autowired in.fixna.platform.consulting.audit.AuditLogRepository consultingAuditLogs;
    @Autowired in.fixna.platform.localboost.common.audit.AuditLogRepository localboostAuditLogs;
    @Autowired TransactionTemplate transactions;
    @PersistenceContext EntityManager entityManager;

    @Test
    void loginAuditWithNullDetailPersists() {
        // The exact production call on POST /api/v1/platform/auth/login:
        // sessionEstablished() -> audit.record("LOGIN_SUCCESS", userId, null, product)
        // which delegates to the 5-arg overload with detailJson == null.
        assertThatCode(() -> securityAudit.record("LOGIN_SUCCESS", UUID.randomUUID(), null, "PLATFORM"))
                .doesNotThrowAnyException();
        assertThat(identityAuditEvents.findAll())
                .anyMatch(e -> "LOGIN_SUCCESS".equals(e.getEventType()) && e.getDetail() == null);
    }

    @Test
    void identityAuditWithJsonDetailPersistsAndRoundTrips() {
        transactions.executeWithoutResult(status -> {
            CentralIdentityAuditEvent event = CentralIdentityAuditEvent.builder()
                    .eventType("LOGIN_SUCCESS")
                    .userId(UUID.randomUUID())
                    .tenantId(null)
                    .productCode("PLATFORM")
                    .requestId("it-request")
                    .detail("{\"outcome\":\"ok\"}")
                    .build();
            entityManager.persist(event);
            entityManager.flush();
            entityManager.clear();
            CentralIdentityAuditEvent reloaded = entityManager.find(
                    CentralIdentityAuditEvent.class, event.getId());
            assertThat(reloaded.getDetail()).isEqualTo("{\"outcome\":\"ok\"}");
        });
    }

    @Test
    void consultingAuditLogMetadataPersistsNullAndJson() {
        transactions.executeWithoutResult(status -> {
            var withJson = new in.fixna.platform.consulting.audit.AuditLog();
            withJson.setTenantId(UUID.randomUUID());
            withJson.setUserId(UUID.randomUUID());
            withJson.setAction("proposal.created");
            withJson.setMetadata("{\"source\":\"it\"}");
            consultingAuditLogs.saveAndFlush(withJson);

            var withNull = new in.fixna.platform.consulting.audit.AuditLog();
            withNull.setTenantId(UUID.randomUUID());
            withNull.setAction("proposal.viewed");
            withNull.setMetadata(null);
            var savedNull = consultingAuditLogs.saveAndFlush(withNull);
            assertThat(savedNull.getId()).isNotNull();
        });
    }

    @Test
    void localboostAuditLogMetadataPersistsNullAndJson() {
        transactions.executeWithoutResult(status -> {
            var withJson = new in.fixna.platform.localboost.common.audit.AuditLog();
            withJson.setTenantId(UUID.randomUUID());
            withJson.setUserId(UUID.randomUUID());
            withJson.setAction("campaign.launched");
            withJson.setMetadata("{\"campaignId\":\"42\"}");
            localboostAuditLogs.saveAndFlush(withJson);

            var withNull = new in.fixna.platform.localboost.common.audit.AuditLog();
            withNull.setTenantId(UUID.randomUUID());
            withNull.setAction("campaign.paused");
            withNull.setMetadata(null);
            var savedNull = localboostAuditLogs.saveAndFlush(withNull);
            assertThat(savedNull.getId()).isNotNull();
        });
    }
}

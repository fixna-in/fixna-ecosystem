package in.fixna.platform.common.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.EnabledIfDockerAvailable;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Live reproduction of the 2026-12-10 incident (SQLState 42501,
 * {@code permission denied for table website_audit_jobs}): the owner creates
 * {@code websiteaudit.website_audit_jobs} with NO grants to
 * {@code platform_user} — exactly what happens when the provisioning script
 * ran before the first Flyway boot, or Flyway created tables as a role other
 * than {@code fixna_user} so the default privileges never matched.
 *
 * <p>Asserts the repair path against a real PostgreSQL: the per-schema grant
 * migration ({@code websiteaudit/V6}) lets {@code platform_user} run the
 * worker's lease-recovery UPDATE, while DDL/TRUNCATE stay denied (least
 * privilege preserved). Runs in CI (Docker available); skipped locally
 * without Docker.
 */
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfDockerAvailable
class PlatformUserGrantMigrationIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("platform_db")
                    .withUsername("fixna_user")
                    .withPassword("fixna_user");

    @Test
    void grantMigrationRepairsMissingPlatformUserUpdatePrivilege() throws Exception {
        try (Connection owner = connect(POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement ddl = owner.createStatement()) {
            createIncidentSchema(ddl);

            // Precondition: reproduces the incident exactly.
            try (Connection app = connect("platform_user", "platform_user")) {
                assertThatCode(() -> app.createStatement().executeUpdate(REQUEUE_SQL))
                        .isInstanceOf(SQLException.class)
                        .hasMessageContaining("permission denied for table website_audit_jobs");
            }

            // Repair: the shipped websiteaudit/V6 grant migration body.
            ddl.execute(grantSql());
            verifyRepaired(ddl);
        }
    }

    private static void createIncidentSchema(Statement ddl) throws SQLException {
        ddl.execute("CREATE ROLE platform_user LOGIN PASSWORD 'platform_user'");
        ddl.execute("CREATE SCHEMA websiteaudit AUTHORIZATION fixna_user");
        ddl.execute("GRANT CONNECT ON DATABASE platform_db TO platform_user");
        ddl.execute("GRANT USAGE ON SCHEMA websiteaudit TO platform_user");
        // Mirrors websiteaudit/V1+V3 ownership shape; deliberately NO table grants.
        ddl.execute("CREATE TABLE websiteaudit.tenants "
                + "(id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name VARCHAR(200) NOT NULL)");
        ddl.execute("""
                CREATE TABLE websiteaudit.website_audit_jobs (
                    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                    tenant_id UUID NOT NULL REFERENCES websiteaudit.tenants(id),
                    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED',
                    locked_by VARCHAR(100),
                    lease_expires_at TIMESTAMPTZ,
                    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
                )""");
    }

    private static void verifyRepaired(Statement ddl) throws SQLException {
        try (Connection app = connect("platform_user", "platform_user");
             Statement stmt = app.createStatement()) {
            assertThatCode(() -> stmt.executeUpdate(REQUEUE_SQL))
                    .doesNotThrowAnyException();
            // Least privilege preserved: no DDL, no TRUNCATE for the app user.
            assertThatCode(() -> stmt.execute("CREATE TABLE websiteaudit.nope (id INT)"))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("permission denied for schema websiteaudit");
            assertThatCode(() -> stmt.execute("TRUNCATE websiteaudit.website_audit_jobs"))
                    .isInstanceOf(SQLException.class)
                    .hasMessageContaining("permission denied for table website_audit_jobs");
        }
        // Default privileges cover tables created afterwards by the owner.
        ddl.execute("CREATE TABLE websiteaudit.future_table "
                + "(id UUID PRIMARY KEY DEFAULT gen_random_uuid())");
        try (Connection app = connect("platform_user", "platform_user");
             Statement stmt = app.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT has_table_privilege('platform_user',"
                             + " 'websiteaudit.future_table'::regclass, 'UPDATE')")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getBoolean(1)).isTrue();
        }
    }

    /** The worker's lease-recovery statement (jobs.requeueExpired), minimized. */
    private static final String REQUEUE_SQL = """
            UPDATE websiteaudit.website_audit_jobs
            SET status = 'QUEUED', locked_by = NULL, updated_at = now()
            WHERE status = 'RUNNING'
              AND (lease_expires_at IS NULL OR lease_expires_at < now())""";

    /** Body of the shipped websiteaudit/V6 grant migration (kept in sync by PlatformUserGrantMigrationTest). */
    private static String grantSql() {
        return """
                DO $$
                BEGIN
                    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'platform_user') THEN
                        GRANT USAGE ON SCHEMA websiteaudit TO platform_user;
                        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA websiteaudit TO platform_user;
                        GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA websiteaudit TO platform_user;
                        REVOKE TRUNCATE, REFERENCES, TRIGGER ON ALL TABLES IN SCHEMA websiteaudit FROM platform_user;
                        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA websiteaudit
                            GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO platform_user;
                        ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA websiteaudit
                            GRANT SELECT, UPDATE ON SEQUENCES TO platform_user;
                    END IF;
                END $$;
                """;
    }

    private static Connection connect(String user, String password) throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), user, password);
    }
}


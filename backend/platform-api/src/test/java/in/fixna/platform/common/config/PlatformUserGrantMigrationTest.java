package in.fixna.platform.common.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression guard for the 2026-12-10 incident: the website-audit worker
 * failed every tick with {@code permission denied for table website_audit_jobs}
 * (SQLState 42501) because {@code platform_user} had schema USAGE but no DML
 * grants — provisioning only grants tables that exist when it runs, and the
 * default-privilege safety net only matches the role that created the table.
 *
 * <p>Each {@code platform-api} schema must ship a grant migration as its next
 * version after the consolidated baseline, so a redeploy repairs an affected
 * database automatically (Flyway runs as the owner {@code fixna_user}).
 * Versions are pinned here: if a schema gains a later migration, bump the pin
 * deliberately — never delete a shipped grant migration (Flyway history on
 * deployed databases references it).
 */
class PlatformUserGrantMigrationTest {

    /** schema -> expected next migration file under db/migration/<schema>/. */
    private static final Map<String, String> EXPECTED_GRANT_MIGRATIONS = new LinkedHashMap<>();

    static {
        // platform V5 (central identity) re-asserts grants for its new tables;
        // the V4 baseline file remains applied on existing databases.
        EXPECTED_GRANT_MIGRATIONS.put("platform", "V5__central_identity_sessions_tenancy.sql");
        EXPECTED_GRANT_MIGRATIONS.put("localboost", "V12__grant_platform_user_dml.sql");
        EXPECTED_GRANT_MIGRATIONS.put("consulting", "V20__grant_platform_user_dml.sql");
        EXPECTED_GRANT_MIGRATIONS.put("hospitality", "V5__grant_platform_user_dml.sql");
        EXPECTED_GRANT_MIGRATIONS.put("websiteaudit", "V6__grant_platform_user_dml.sql");
        EXPECTED_GRANT_MIGRATIONS.put("invoiceassistant", "V11__grant_platform_user_dml.sql");
    }

    @Test
    void everySchemaShipsConditionalPlatformUserGrantMigration() throws IOException {
        for (Map.Entry<String, String> entry : EXPECTED_GRANT_MIGRATIONS.entrySet()) {
            String schema = entry.getKey();
            String file = entry.getValue();
            ClassPathResource resource =
                    new ClassPathResource("db/migration/" + schema + "/" + file);
            assertThat(resource.exists())
                    .as("grant migration db/migration/%s/%s must exist", schema, file)
                    .isTrue();

            String sql = resource.getContentAsString(StandardCharsets.UTF_8);
            assertThat(sql)
                    .as("migration %s/%s must no-op when platform_user is absent "
                            + "(single-user local dev / Testcontainers)", schema, file)
                    .contains("pg_roles")
                    .contains("platform_user");
            assertThat(sql)
                    .as("migration %s/%s must grant read/write DML only, never DDL", schema, file)
                    .contains("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA " + schema
                            + " TO platform_user")
                    .contains("GRANT SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA " + schema
                            + " TO platform_user")
                    .doesNotContain("GRANT ALL")
                    // The REVOKE line mentions these privileges on purpose (least privilege);
                    // they must never be GRANTed to the app user.
                    .doesNotContain("GRANT TRUNCATE")
                    .doesNotContain("GRANT REFERENCES");
            assertThat(sql)
                    .as("migration %s/%s must re-assert default privileges for future tables", schema, file)
                    .contains("ALTER DEFAULT PRIVILEGES FOR ROLE fixna_user IN SCHEMA " + schema);
        }
    }
}

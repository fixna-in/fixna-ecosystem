package in.fixna.platform.common.config;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.autoconfigure.flyway.FlywayProperties;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Consolidated Flyway strategy: one Flyway instance (and therefore one
 * {@code flyway_schema_history} table, scoped version numbering, and
 * rollback safety) per PostgreSQL schema inside the single
 * {@code platform_db} database.
 *
 * <p>Schemas migrate in dependency order: {@code platform} (shared identity)
 * first, then product modules. Each module's original migration files keep
 * their original version numbers (e.g. localboost V1..V11) because versions
 * never collide across schema-scoped histories — no renumbering, no history
 * rewrite (spec section 4). Schemas must pre-exist (see
 * {@code tools/platform/sql/create-platform-database.sql}); Flyway is
 * invoked with {@code createSchemas(false)} so missing schemas fail loudly
 * instead of being silently created by an application user.
 *
 * <p>{@code outOfOrder(true)} is deliberate: migrations restored from the
 * standalone services (e.g. consulting V17/V18) can sit below a schema's
 * current version on databases that already migrated past them (V19).
 * Without it, Flyway validation fails boot with "Detected resolved
 * migration not applied to database" even though the gap-fill is safe.
 *
 * <p><strong>Least-privilege split (Option 1):</strong> the application
 * datasource connects as {@code platform_user}, which has read/write (DML only)
 * access — it cannot run DDL. Migrations therefore connect with the separate
 * Flyway credentials ({@code spring.flyway.user} / {@code spring.flyway.password},
 * e.g. {@code fixna_user}), which own the database and schemas and can create
 * tables. When the Flyway credentials are blank (local dev convenience), the
 * datasource credentials are used as fallback. Passwords are never logged.
 */
@Configuration
public class FlywaySchemaStrategy {

    private static final Logger LOG = LoggerFactory.getLogger(FlywaySchemaStrategy.class);

    /** Migration order: platform first, then each product module. */
    static final String[] SCHEMAS = {
            "platform", "localboost", "consulting", "hospitality", "websiteaudit", "invoiceassistant"
    };

    @Bean
    public FlywayMigrationStrategy flywayMigrationStrategy(
            DataSourceProperties dataSourceProperties, FlywayProperties flywayProperties) {
        return flyway -> {
            String url = StringUtils.hasText(flywayProperties.getUrl())
                    ? flywayProperties.getUrl() : dataSourceProperties.getUrl();
            // Pair-wise fallback: never mix a Flyway user with the app password
            // (that guarantees an auth failure). Only when BOTH Flyway
            // credentials are blank do we fall back to the datasource pair.
            boolean flywayCredsConfigured = StringUtils.hasText(flywayProperties.getUser())
                    || StringUtils.hasText(flywayProperties.getPassword());
            String user = flywayCredsConfigured
                    ? flywayProperties.getUser() : dataSourceProperties.getUsername();
            String password = flywayCredsConfigured
                    ? flywayProperties.getPassword() : dataSourceProperties.getPassword();
            boolean flywayUserIsAppUser = user != null && user.equals(dataSourceProperties.getUsername());
            for (String schema : SCHEMAS) {
                FluentConfiguration config = Flyway.configure()
                        .dataSource(url, user, password)
                        .locations("classpath:db/migration/" + schema)
                        .defaultSchema(schema)
                        .schemas(schema)
                        .outOfOrder(true)
                        .createSchemas(false);
                LOG.info("Running Flyway migrations for schema={} location=db/migration/{} user={}",
                        schema, schema, user);
                config.load().migrate();
            }
            if (flywayUserIsAppUser) {
                LOG.warn("Flyway is running as the application datasource user ({}); in production set "
                        + "SPRING_FLYWAY_USER/SPRING_FLYWAY_PASSWORD to the DDL-capable owner role "
                        + "(fixna_user) so the app user stays read/write-only.", user);
            }
        };
    }
}
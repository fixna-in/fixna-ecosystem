package in.fixna.platform;

import java.util.HashMap;
import java.util.Map;

import jakarta.persistence.Column;

import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.mapping.PersistentClass;
import org.hibernate.type.SqlTypes;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression guard for the 2026-12-11 login outage
 * ({@code POST /api/v1/platform/auth/login} → HTTP 500,
 * {@code column "detail" is of type jsonb but expression is of type
 * character varying}).
 *
 * <p>{@code CentralIdentityAuditEvent.detail} (and the consulting/localboost
 * {@code AuditLog.metadata}) map a Java {@code String} onto a {@code jsonb}
 * column via {@code columnDefinition = "jsonb"} only. Without
 * {@code @JdbcTypeCode(SqlTypes.JSON)} Hibernate binds the value as
 * {@code VARCHAR} and PostgreSQL rejects every INSERT — including the
 * {@code null} detail written on login — so valid logins returned 500.
 *
 * <p>This test needs no database (same offline-metadata technique as
 * {@link EntityNameUniquenessTest}): it builds Hibernate metadata for the
 * three entities and asserts their JSON-text columns resolve to the JSON
 * JDBC type. The live INSERT behaviour against real PostgreSQL is covered by
 * {@code JsonbAuditPersistenceIT} (Testcontainers, runs in CI).
 */
class JsonbStringBindingTest {

    private static final Map<String, String> JSON_TEXT_FIELDS = Map.of(
            "in.fixna.platform.identity.model.CentralIdentityAuditEvent#detail", "detail",
            "in.fixna.platform.consulting.audit.AuditLog#metadata", "metadata",
            "in.fixna.platform.localboost.common.audit.AuditLog#metadata", "metadata");

    @Test
    void jsonTextColumnsResolveToJsonJdbcType() {
        Metadata metadata = buildMetadata();
        for (Map.Entry<String, String> expected : JSON_TEXT_FIELDS.entrySet()) {
            String entityClass = expected.getKey().substring(0, expected.getKey().indexOf('#'));
            String columnName = expected.getValue();
            // Match on the Java class name (PersistentClass.getClassName()):
            // JPA entity names differ (CentralIdentityAuditEvent / AuditLog /
            // LocalboostAuditLog), so getEntityBinding(FQCN) would miss.
            PersistentClass persistentClass = metadata.getEntityBindings().stream()
                    .filter(pc -> entityClass.equals(pc.getClassName()))
                    .findFirst()
                    .orElse(null);
            assertThat(persistentClass)
                    .as("entity %s must be mapped", entityClass)
                    .isNotNull();
            org.hibernate.mapping.Column column = persistentClass.getTable().getColumns().stream()
                    .filter(c -> columnName.equalsIgnoreCase(c.getName()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError(
                            "column " + columnName + " not found on " + entityClass));
            assertThat(column.getSqlTypeCode())
                    .as("%s.%s must bind as JSON (SqlTypes.JSON=%d), not VARCHAR, "
                            + "or PostgreSQL rejects inserts into the jsonb column",
                            entityClass, columnName, SqlTypes.JSON)
                    .isEqualTo(SqlTypes.JSON);
        }
    }

    private static Metadata buildMetadata() {
        Map<String, Object> settings = new HashMap<>();
        settings.put(AvailableSettings.DIALECT, "org.hibernate.dialect.PostgreSQLDialect");
        settings.put("hibernate.temp.use_jdbc_metadata_defaults", false);
        settings.put(AvailableSettings.JAKARTA_HBM2DDL_DATABASE_ACTION, "none");
        MetadataSources sources = new MetadataSources(
                new StandardServiceRegistryBuilder().applySettings(settings).build());
        sources.addAnnotatedClass(in.fixna.platform.identity.model.CentralIdentityAuditEvent.class);
        sources.addAnnotatedClass(in.fixna.platform.consulting.audit.AuditLog.class);
        sources.addAnnotatedClass(in.fixna.platform.localboost.common.audit.AuditLog.class);
        return sources.buildMetadata();
    }

    /** Keeps the columnDefinition=jsonb precondition explicit (test premise). */
    @Test
    void jsonTextFieldsKeepJsonbColumnDefinition() throws Exception {
        assertThat(columnDefinition(
                in.fixna.platform.identity.model.CentralIdentityAuditEvent.class, "detail"))
                .isEqualTo("jsonb");
        assertThat(columnDefinition(in.fixna.platform.consulting.audit.AuditLog.class, "metadata"))
                .isEqualTo("jsonb");
        assertThat(columnDefinition(
                in.fixna.platform.localboost.common.audit.AuditLog.class, "metadata"))
                .isEqualTo("jsonb");
    }

    private static String columnDefinition(Class<?> entity, String fieldName) throws Exception {
        Column column = entity.getDeclaredField(fieldName).getAnnotation(Column.class);
        return column == null ? null : column.columnDefinition();
    }
}

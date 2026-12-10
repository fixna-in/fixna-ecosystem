package in.fixna.platform;

import java.io.File;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.Entity;

import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Regression guard for the consolidated platform-api boot crash
 * (2026-12-09): {@code Entity classes [...consulting...Tenant] and
 * [...hospitality...Tenant] share the entity name 'Tenant'}.
 *
 * <p>Every product module ships its own {@code Tenant} / {@code User} /
 * {@code TenantMembership} / {@code AuditLog} / {@code AiUsageLog} /
 * {@code RefreshToken} entities, so each module's copies must declare a
 * distinct {@code @Entity(name = ...)} (consulting keeps the canonical
 * name; the other modules are prefixed, e.g. {@code HospitalityTenant}).
 * An earlier fix commit (7521f0b) only deleted lock files, so the
 * duplicates shipped to production.
 *
 * <p>This test needs no database: Hibernate validates entity-name
 * uniqueness while building {@link Metadata} — the same step that fails
 * during {@code EntityManagerFactory} initialisation at boot.
 */
class EntityNameUniquenessTest {

    @Test
    void allScannedEntityNamesAreDistinct() throws Exception {
        List<Class<?>> entityClasses = scanEntityClasses("in.fixna.platform");
        assertThat(entityClasses).isNotEmpty();

        // Hibernate itself rejects duplicate entity names here — exactly the
        // production failure ("share the entity name ... (entity names must
        // be distinct)").
        assertThatCode(() -> buildMetadata(entityClasses))
                .as("all %d entity classes under in.fixna.platform must have distinct JPA entity names",
                        entityClasses.size())
                .doesNotThrowAnyException();
    }

    private static Metadata buildMetadata(List<Class<?>> entityClasses) {
        Map<String, Object> settings = new HashMap<>();
        settings.put(AvailableSettings.DIALECT, "org.hibernate.dialect.PostgreSQLDialect");
        // Metadata building must not require a live database connection:
        // without these, Hibernate opens a JDBC connection while building
        // the Database metadata (JdbcEnvironment) and fails offline.
        settings.put("hibernate.temp.use_jdbc_metadata_defaults", false);
        settings.put(AvailableSettings.JAKARTA_HBM2DDL_DATABASE_ACTION, "none");

        MetadataSources sources = new MetadataSources(
                new StandardServiceRegistryBuilder().applySettings(settings).build());
        entityClasses.forEach(sources::addAnnotatedClass);
        return sources.buildMetadata();
    }

    /** Minimal classpath scan for {@code @Entity} classes in a package tree. */
    private static List<Class<?>> scanEntityClasses(String basePackage) throws Exception {
        String basePath = basePackage.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        List<Class<?>> entities = new ArrayList<>();
        Enumeration<URL> roots = classLoader.getResources(basePath);
        while (roots.hasMoreElements()) {
            URL root = roots.nextElement();
            if (!"file".equals(root.getProtocol())) {
                continue; // tests always run from target/classes
            }
            Path dir = Path.of(new File(root.toURI()).getPath());
            try (var stream = Files.walk(dir)) {
                stream.filter(p -> p.toString().endsWith(".class"))
                        .filter(p -> !p.getFileName().toString().contains("$"))
                        .forEach(p -> {
                            String rel = dir.relativize(p).toString()
                                    .replace(File.separatorChar, '.');
                            String className = basePackage + '.' +
                                    rel.substring(0, rel.length() - ".class".length());
                            try {
                                Class<?> clazz = Class.forName(className, false, classLoader);
                                if (!Modifier.isAbstract(clazz.getModifiers())
                                        && clazz.isAnnotationPresent(Entity.class)) {
                                    entities.add(clazz);
                                }
                            } catch (ClassNotFoundException | LinkageError ignored) {
                                // Non-entity or unloadable classes are not our concern here.
                            }
                        });
            }
        }
        return entities;
    }
}

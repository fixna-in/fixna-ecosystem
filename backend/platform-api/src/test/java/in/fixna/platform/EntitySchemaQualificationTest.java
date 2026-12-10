package in.fixna.platform;

import java.io.File;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.net.JarURLConnection;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression guard for the 2026-12-10 boot crash
 * ("Schema-validation: missing table [subscriptions]").
 *
 * <p>Every entity scanned from {@code in.fixna.platform} must declare an
 * explicit {@code @Table(schema = ...)} so Hibernate validates it in its
 * module schema — except the two shared {@code fixna-platform-common}
 * billing entities, which must stay <em>unqualified</em>: the standalone
 * APIs scan them in their own {@code public} schema, so pinning a schema in
 * the shared lib would break them. In platform-api they resolve via
 * {@code hibernate.default_schema=platform} to
 * {@code platform.subscriptions} / {@code platform.webhook_events}
 * (created by {@code platform/V3__create_billing_tables.sql}).
 *
 * <p>This test enumerates every {@code @Entity} class and would have failed
 * on the pre-fix tree (consulting {@code TenantMembership} /
 * {@code ClientPortalMembership} were unqualified while their tables live
 * in the {@code consulting} schema).
 */
class EntitySchemaQualificationTest {

    /** Shared-lib entities that must remain unqualified (see class Javadoc). */
    private static final Set<String> UNQUALIFIED_SHARED_ENTITIES = Set.of(
            "in.fixna.platform.billing.Subscription",
            "in.fixna.platform.billing.WebhookEvent");

    @Test
    void everyEntityDeclaresExplicitSchemaExceptSharedBilling() throws Exception {
        List<Class<?>> entityClasses = scanEntityClasses("in.fixna.platform");
        assertThat(entityClasses).isNotEmpty();

        Map<String, String> unqualified = new LinkedHashMap<>();
        for (Class<?> entityClass : entityClasses) {
            Table table = entityClass.getAnnotation(Table.class);
            String schema = table == null ? "" : table.schema();
            if (schema == null || schema.isBlank()) {
                unqualified.put(entityClass.getName(),
                        table == null ? "(no @Table)" : "@Table(name=\"" + table.name() + "\")");
            }
        }

        assertThat(unqualified.keySet())
                .as("unqualified @Table entities must be exactly the shared billing entities "
                        + "(resolved via hibernate.default_schema=platform); unqualified found: %s",
                        unqualified)
                .containsExactlyInAnyOrderElementsOf(UNQUALIFIED_SHARED_ENTITIES);
    }

    /**
     * Minimal classpath scan for {@code @Entity} classes in a package tree,
     * covering both {@code file:} roots (target/classes) and {@code jar:}
     * roots (dependency jars such as fixna-platform-common — Hibernate scans
     * those at boot too, which is how the unqualified billing entities were
     * picked up and failed validation).
     */
    private static List<Class<?>> scanEntityClasses(String basePackage) throws Exception {
        String basePath = basePackage.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        List<Class<?>> entities = new ArrayList<>();
        Enumeration<URL> roots = classLoader.getResources(basePath);
        while (roots.hasMoreElements()) {
            URL root = roots.nextElement();
            if ("file".equals(root.getProtocol())) {
                Path dir = Path.of(new File(root.toURI()).getPath());
                try (var stream = Files.walk(dir)) {
                    stream.filter(p -> p.toString().endsWith(".class"))
                            .filter(p -> !p.getFileName().toString().contains("$"))
                            .forEach(p -> {
                                String rel = dir.relativize(p).toString()
                                        .replace(File.separatorChar, '.');
                                addIfEntity(entities, basePackage + '.' +
                                        rel.substring(0, rel.length() - ".class".length()),
                                        classLoader);
                            });
                }
            } else if ("jar".equals(root.getProtocol())) {
                JarURLConnection connection = (JarURLConnection) root.openConnection();
                try (JarFile jar = connection.getJarFile()) {
                    Enumeration<JarEntry> entries = jar.entries();
                    while (entries.hasMoreElements()) {
                        String name = entries.nextElement().getName();
                        if (name.startsWith(basePath + "/") && name.endsWith(".class")
                                && !name.contains("$")) {
                            addIfEntity(entities,
                                    name.substring(0, name.length() - ".class".length())
                                            .replace('/', '.'),
                                    classLoader);
                        }
                    }
                }
            }
        }
        return entities;
    }

    private static void addIfEntity(List<Class<?>> entities, String className,
                                    ClassLoader classLoader) {
        try {
            Class<?> clazz = Class.forName(className, false, classLoader);
            if (!Modifier.isAbstract(clazz.getModifiers())
                    && clazz.isAnnotationPresent(Entity.class)) {
                entities.add(clazz);
            }
        } catch (ClassNotFoundException | LinkageError ignored) {
            // Non-entity or unloadable classes are not our concern here.
        }
    }
}

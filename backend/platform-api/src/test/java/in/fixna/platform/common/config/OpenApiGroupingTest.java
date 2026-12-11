package in.fixna.platform.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.ClassUtils;
import org.springframework.util.PathMatcher;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import in.fixna.platform.localboost.common.config.OpenApiConfig;

/**
 * Product grouping contract: every product module serves under
 * {@code /api/v1/<product>/**} and the matching Swagger group must cover
 * exactly that prefix. Shared identity/contact/health surface belongs to
 * the {@code platform} group. Guards against a controller silently
 * escaping its product group (e.g. a missing class-level prefix).
 *
 * <p>Also locks the Swagger {@code @Tag} contract: exactly one tag per
 * controller, named after its product module (shared surface:
 * {@code platform}), so Swagger UI renders a single heading per product
 * instead of per-feature sub-headings and no controller falls back to an
 * auto-generated tag such as {@code auth-controller}.
 */
class OpenApiGroupingTest {

    /** module package segment -> URL segment (AGENTS.md product table). */
    private static final Map<String, String> MODULE_TO_URL = Map.of(
            "consulting", "/api/v1/consulting",
            "localboost", "/api/v1/localboost",
            "hospitality", "/api/v1/hospitality",
            "websiteaudit", "/api/v1/website-audit",
            "invoiceassistant", "/api/v1/invoice-assistant");

    /** module package segment -> Swagger tag name (one heading per product). */
    private static final Map<String, String> MODULE_TO_TAG = Map.of(
            "consulting", "consulting",
            "localboost", "localboost",
            "hospitality", "hospitality",
            "websiteaudit", "website-audit",
            "invoiceassistant", "invoice-assistant");

    private static final PathMatcher MATCHER = new AntPathMatcher();

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void groupsAreBoundToProductPrefixes() {
        assertGroup(config.consultingGroup(), "consulting", "/api/v1/consulting/**");
        assertGroup(config.localBoostGroup(), "localboost", "/api/v1/localboost/**");
        assertGroup(config.hospitalityGroup(), "hospitality", "/api/v1/hospitality/**");
        assertGroup(config.websiteAuditGroup(), "website-audit", "/api/v1/website-audit/**");
        assertGroup(config.invoiceAssistantGroup(), "invoice-assistant", "/api/v1/invoice-assistant/**");

        GroupedOpenApi platform = config.platformGroup();
        assertThat(platform.getGroup()).isEqualTo("platform");
        assertThat(platform.getPathsToMatch()).containsExactlyInAnyOrder(
                "/api/v1/platform/**", "/api/v1/contact", "/api/v1/health/**");
    }

    @Test
    void groupPatternsMatchRepresentativeProductPaths() {
        Map<String, String> groups = Map.of(
                "consulting", "/api/v1/consulting/clients",
                "localboost", "/api/v1/localboost/campaigns",
                "hospitality", "/api/v1/hospitality/me",
                "website-audit", "/api/v1/website-audit/audits",
                "invoice-assistant", "/api/v1/invoice-assistant/invoices");
        groups.forEach((group, samplePath) -> {
            String pattern = "/api/v1/" + group + "/**";
            assertThat(MATCHER.match(pattern, samplePath))
                    .as("%s should match %s", pattern, samplePath).isTrue();
        });
    }

    private static void assertGroup(GroupedOpenApi group, String name, String pattern) {
        assertThat(group.getGroup()).isEqualTo(name);
        assertThat(group.getPathsToMatch()).containsExactly(pattern);
    }

    @Test
    void openApiDefinesOneTagHeaderPerProduct() {
        var tags = config.fixnaOpenAPI().getTags();
        assertThat(tags).extracting(io.swagger.v3.oas.models.tags.Tag::getName)
                .containsExactlyInAnyOrder(
                        "consulting", "localboost", "hospitality",
                        "website-audit", "invoice-assistant", "platform");
    }

    @Test
    void everyControllerUsesExactlyItsProductTag() throws IOException {
        Path javaRoot = Path.of("src/main/java/in/fixna/platform");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(javaRoot)) {
            walk.filter(p -> p.getFileName().toString().endsWith("Controller.java"))
                .forEach(controllerFile -> {
                    String fqn = "in.fixna.platform." + javaRoot.relativize(controllerFile).toString()
                            .replace('\\', '.').replace('/', '.')
                            .replaceAll("\\.java$", "");
                    String[] segments = fqn.split("\\.");
                    String module = segments.length > 3 ? segments[3] : "";
                    String expected = MODULE_TO_TAG.getOrDefault(module, "platform");
                    Class<?> clazz;
                    try {
                        clazz = ClassUtils.forName(fqn, OpenApiGroupingTest.class.getClassLoader());
                    } catch (ClassNotFoundException | LinkageError e) {
                        violations.add(fqn + " (class not loadable)");
                        return;
                    }
                    Tag tag = clazz.getAnnotation(Tag.class);
                    if (tag == null || !tag.name().equals(expected)) {
                        violations.add(fqn + " -> "
                                + (tag == null ? "<none>" : tag.name())
                                + " (expected \"" + expected + "\")");
                    }
                });
        }
        assertThat(violations).as("controllers without their product @Tag").isEmpty();
    }

    @Test
    void everyControllerPathFallsUnderItsModuleGroup() throws IOException {
        Path javaRoot = Path.of("src/main/java/in/fixna/platform");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(javaRoot)) {
            walk.filter(p -> p.getFileName().toString().endsWith("Controller.java"))
                .forEach(controllerFile -> {
                    String fqn = "in.fixna.platform." + javaRoot.relativize(controllerFile).toString()
                            .replace('\\', '.').replace('/', '.')
                            .replaceAll("\\.java$", "");
                    String[] segments = fqn.split("\\.");
                    String module = segments.length > 3 ? segments[3] : ""; // in.fixna.platform.<module>.*
                    String expectedPrefix = MODULE_TO_URL.get(module);
                    if (expectedPrefix == null) {
                        return; // shared surface (common/contact/identity) -> platform group
                    }
                    for (String path : effectivePaths(fqn)) {
                        String effective = path.isBlank() ? expectedPrefix : path;
                        if (!effective.equals(expectedPrefix)
                                && !effective.startsWith(expectedPrefix + "/")) {
                            violations.add(fqn + " -> " + effective
                                    + " (expected under " + expectedPrefix + "/**)");
                        }
                    }
                });
        }
        assertThat(violations).as("controllers escaping their product prefix").isEmpty();
    }

    /** Class-level @RequestMapping value joined with each method-level mapping. */
    private static List<String> effectivePaths(String controllerFqn) {
        Class<?> clazz;
        try {
            clazz = ClassUtils.forName(controllerFqn, OpenApiGroupingTest.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return List.of();
        }
        String basePath = "";
        RequestMapping classMapping = clazz.getAnnotation(RequestMapping.class);
        if (classMapping != null && classMapping.value().length > 0) {
            basePath = classMapping.value()[0];
        }
        final String base = basePath;
        List<String> paths = new ArrayList<>();
        ReflectionUtils.doWithMethods(clazz, method -> {
            for (String p : methodPaths(method)) {
                paths.add(base + p);
            }
        });
        return paths.isEmpty() ? List.of(base) : paths;
    }

    private static List<String> methodPaths(Method method) {
        List<String> out = new ArrayList<>();
        GetMapping get = method.getAnnotation(GetMapping.class);
        if (get != null) {
            out.addAll(List.of(get.value().length > 0 ? get.value() : get.path()));
        }
        PostMapping post = method.getAnnotation(PostMapping.class);
        if (post != null) {
            out.addAll(List.of(post.value().length > 0 ? post.value() : post.path()));
        }
        PutMapping put = method.getAnnotation(PutMapping.class);
        if (put != null) {
            out.addAll(List.of(put.value().length > 0 ? put.value() : put.path()));
        }
        PatchMapping patch = method.getAnnotation(PatchMapping.class);
        if (patch != null) {
            out.addAll(List.of(patch.value().length > 0 ? patch.value() : patch.path()));
        }
        DeleteMapping delete = method.getAnnotation(DeleteMapping.class);
        if (delete != null) {
            out.addAll(List.of(delete.value().length > 0 ? delete.value() : delete.path()));
        }
        RequestMapping rm = method.getAnnotation(RequestMapping.class);
        if (rm != null) {
            out.addAll(List.of(rm.value().length > 0 ? rm.value() : rm.path()));
        }
        return out;
    }
}

package in.fixna.platform.consulting.security;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeploymentReadinessTest {

    @Test
    void flywayMigrationsCoverMvpPhases() throws Exception {
        try (Stream<Path> files = Files.list(migrationDirectory())) {
            List<String> versions = files
                    .filter(path -> path.getFileName().toString().startsWith("V"))
                    .map(path -> path.getFileName().toString())
                    .sorted(Comparator.comparingInt(DeploymentReadinessTest::migrationVersion))
                    .toList();
            // Consulting-domain migrations only (V1-V9, V15, V19); the
            // website-audit/invoice/subscription slices from the standalone
            // consulting-api now live in their own module schemas. V20 is the
            // platform_user DML-grant repair migration (2026-12-10, SQLState
            // 42501) — platform-api only, pinned by PlatformUserGrantMigrationTest.
            // V21 is the fully-central auth re-key (CENTRAL_AUTH_PROGRESS.md Chunk 6);
            // V22 retires the client-portal refresh-token table (Chunk 7).
            assertThat(versions).hasSizeGreaterThanOrEqualTo(14);
            assertThat(versions.getFirst()).startsWith("V1__");
            assertThat(versions).contains("V19__seed_fixna_user.sql");
            assertThat(versions.getLast()).startsWith("V22__");
        }
    }

    private static int migrationVersion(String fileName) {
        return Integer.parseInt(fileName.substring(1, fileName.indexOf("__")));
    }

    @Test
    void productionProfileDisablesSwagger() throws Exception {
        String yaml = Files.readString(resourcesDirectory().resolve("application-prod.yml"));
        assertThat(yaml).contains("springdoc:");
        assertThat(yaml).contains("enabled: false");
        assertThat(yaml).contains("FIXNA_HSTS_ENABLED:true");
    }

    @Test
    void dockerfileAndRenderConfigExist() throws Exception {
        Path repoRoot = repoRoot();
        // Consolidated platform-api is the only backend (standalone
        // consulting-api removed 2026-12-10); its Dockerfile + Render
        // blueprint are the deployment contract now.
        assertThat(Files.exists(repoRoot.resolve("backend/platform-api/Dockerfile"))).isTrue();
        assertThat(Files.exists(repoRoot.resolve("render-platform-api.yaml"))).isTrue();
        assertThat(Files.exists(repoRoot.resolve("frontend/consulting-web/vercel.json"))).isTrue();
        assertThat(Files.exists(repoRoot.resolve("docs/database/README.md"))).isTrue();
        String render = Files.readString(repoRoot.resolve("render-platform-api.yaml"));
        assertThat(render).contains("backend/platform-api");
        assertThat(render).contains("/api/v1/health/ready");
    }

    @Test
    void ciRunsPlatformApiAndWebBuilds() throws Exception {
        String workflow = Files.readString(repoRoot().resolve(".github/workflows/ci.yml"));
        assertThat(workflow).contains("platform-api:");
        assertThat(workflow).contains("consulting-web:");
        assertThat(workflow).contains("build:consulting");
    }

    @Test
    void databaseScriptsDocumented() {
        Path repoRoot = repoRoot();
        assertThat(Files.exists(repoRoot.resolve("docs/database/README.md")))
                .isTrue();
    }

    private static Path migrationDirectory() {
        Path direct = resourcesDirectory().resolve("db").resolve("migration").resolve("consulting");
        if (Files.isDirectory(direct)) {
            return direct;
        }
        throw new IllegalStateException("Migration directory not found");
    }

    private static Path resourcesDirectory() {
        Path module = Path.of("").toAbsolutePath();
        Path direct = module.resolve("src").resolve("main").resolve("resources");
        if (Files.isDirectory(direct)) {
            return direct;
        }
        return module.resolve("backend")
                .resolve("platform-api")
                .resolve("src")
                .resolve("main")
                .resolve("resources");
    }

    private static Path repoRoot() {
        Path module = Path.of("").toAbsolutePath();
        if (Files.exists(module.resolve("backend/platform-api/pom.xml"))) {
            return module;
        }
        if (Files.exists(module.resolve("pom.xml"))
                && Files.exists(module.resolve("src/main/resources/application-prod.yml"))) {
            return module.getParent().getParent();
        }
        Path parent = module.getParent();
        if (parent != null && Files.exists(parent.resolve("backend/platform-api/pom.xml"))) {
            return parent;
        }
        return module;
    }
}

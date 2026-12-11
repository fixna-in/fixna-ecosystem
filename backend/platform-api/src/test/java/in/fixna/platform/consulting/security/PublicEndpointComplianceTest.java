package in.fixna.platform.consulting.security;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PublicEndpointComplianceTest {

    @Test
    void jwtFilterBypassesHealthAndDocsOnly() throws Exception {
        // Consolidated filter: public auth endpoints are permitted by
        // SecurityConfig, not bypassed here. The filter skips only health,
        // actuator and API docs; without a Bearer header it passes requests
        // through unauthenticated for permitAll rules to admit.
        Path filter = sourceFile("identity/auth/JwtAuthenticationFilter.java");
        String source = Files.readString(filter);
        assertThat(source).contains("/api/v1/health");
        assertThat(source).contains("/actuator/");
        assertThat(source).contains("/v3/api-docs");
        assertThat(source).contains("/swagger-ui");
    }

    @Test
    void securityConfigPermitsPrefixedPublicAndAuthPaths() throws Exception {
        Path config = sourceFile("common/config/SecurityConfig.java");
        String source = Files.readString(config);
        assertThat(source).contains("/api/v1/platform/auth/signup");
        assertThat(source).contains("/api/v1/platform/auth/platform/login");
        assertThat(source).contains("/api/v1/consulting/public/**");
        // Consulting staff auth was deleted in CENTRAL_AUTH_PROGRESS.md
        // Chunk 6 (fully-central) and the client-portal credential flow was
        // retired in Chunk 7: no consulting auth permitAll may reappear.
        assertThat(source).doesNotContain("/api/v1/consulting/auth/");
        assertThat(source).doesNotContain("/api/v1/consulting/portal/auth/");
        // Hospitality module auth was deleted in CENTRAL_AUTH_PROGRESS.md
        // Chunk 2 (fully-central): no hospitality permitAll may reappear.
        assertThat(source).doesNotContain("/api/v1/hospitality/auth/");
        // WebsiteAudit module auth was deleted in CENTRAL_AUTH_PROGRESS.md
        // Chunk 3 (fully-central): no website-audit permitAll may reappear.
        assertThat(source).doesNotContain("/api/v1/website-audit/auth/");
        // InvoiceAssistant module auth was deleted in CENTRAL_AUTH_PROGRESS.md
        // Chunk 4 (fully-central): no invoice-assistant permitAll may reappear.
        assertThat(source).doesNotContain("/api/v1/invoice-assistant/auth/");
        // LocalBoost module auth was deleted in CENTRAL_AUTH_PROGRESS.md
        // Chunk 5 (fully-central): no localboost permitAll may reappear.
        assertThat(source).doesNotContain("/api/v1/localboost/auth/");
        assertThat(source).contains("/api/v1/localboost/billing/webhooks/**");
        assertThat(source).contains("/api/v1/health/**");
        // Contact submission is logged-in-only: /api/v1/contact must NOT be
        // in the permitAll list (it is covered by the authenticated
        // /api/v1/** matcher instead).
        assertThat(source).doesNotContain("\"/api/v1/contact\"");
    }

    private static Path sourceFile(String relative) {
        Path module = Path.of("").toAbsolutePath();
        Path direct = module.resolve("src").resolve("main").resolve("java").resolve("in").resolve("fixna")
                .resolve("platform")
                .resolve(relative.replace("/", java.io.File.separator));
        if (Files.exists(direct)) {
            return direct;
        }
        return module.resolve("backend")
                .resolve("platform-api")
                .resolve("src")
                .resolve("main")
                .resolve("java")
                .resolve("in")
                .resolve("fixna")
                .resolve("platform")
                .resolve(relative.replace("/", java.io.File.separator));
    }
}

package in.fixna.platform.localboost.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springdoc.core.models.GroupedOpenApi;

/**
 * Base OpenAPI document plus per-product API groups.
 *
 * <p>Every product module serves its controllers under
 * {@code /api/v1/<product>/**} (consulting, localboost, hospitality,
 * website-audit, invoice-assistant); shared identity/contact/health surface
 * lives under {@code /api/v1/platform/**}, {@code /api/v1/contact} and
 * {@code /api/v1/health/**}. The {@link GroupedOpenApi} beans below mirror
 * those prefixes so Swagger UI presents one dropdown group per product:
 * each group serves its own document at {@code /v3/api-docs/<group>} while
 * the ungrouped {@code /v3/api-docs} keeps the full platform surface.
 *
 * <p>Paths are contributed by controllers via springdoc annotations; this
 * keeps the contract-first rule (every visible API change updates the docs).
 * Springdoc stays disabled in the prod profile.
 */
@Configuration
public class OpenApiConfig {

    /** Product URL segment -> Swagger group display name is not needed; group names match the URL segment. */
    private static GroupedOpenApi productGroup(String group, String pathPrefix) {
        return GroupedOpenApi.builder()
                .group(group)
                .pathsToMatch(pathPrefix + "/**")
                .build();
    }

    @Bean
    public OpenAPI fixnaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fixna Platform API")
                        .version("v1")
                        .description(
                                "Consolidated multi-product API (LocalBoost, Consulting, "
                                        + "Hospitality, Website Audit, Invoice Assistant) plus the "
                                        + "shared platform identity/contact surface. Base path /api/v1; "
                                        + "each product is served under /api/v1/<product>/** and grouped "
                                        + "in Swagger UI by product. Tenant scope is resolved from the "
                                        + "authenticated identity, never from client parameters."))
                // One Swagger heading per product: controllers carry only
                // @Tag(name = "<product>"); the header text lives here.
                .tags(java.util.List.of(
                        new Tag().name("consulting").description(
                                "Consulting workspace APIs - clients, engagements, projects, proposals, meetings, invoices and client portal"),
                        new Tag().name("localboost").description(
                                "LocalBoost APIs - businesses, campaigns, audiences, creatives, geo-targets, leads, billing and audit"),
                        new Tag().name("hospitality").description(
                                "Hospitality APIs - sign-in and current-user (me) endpoints"),
                        new Tag().name("website-audit").description(
                                "Website Audit APIs - sign-in, current user and website audit runs"),
                        new Tag().name("invoice-assistant").description(
                                "Invoice Assistant APIs - sign-in, current user, invoice documents and generation jobs"),
                        new Tag().name("platform").description(
                                "Shared platform APIs - central identity and tenants, product discovery and access requests, contact and health")));
    }

    @Bean
    public GroupedOpenApi consultingGroup() {
        return productGroup("consulting", "/api/v1/consulting");
    }

    @Bean
    public GroupedOpenApi localBoostGroup() {
        return productGroup("localboost", "/api/v1/localboost");
    }

    @Bean
    public GroupedOpenApi hospitalityGroup() {
        return productGroup("hospitality", "/api/v1/hospitality");
    }

    @Bean
    public GroupedOpenApi websiteAuditGroup() {
        return productGroup("website-audit", "/api/v1/website-audit");
    }

    @Bean
    public GroupedOpenApi invoiceAssistantGroup() {
        return productGroup("invoice-assistant", "/api/v1/invoice-assistant");
    }

    /** Shared surface: central identity ({@code platform}), contact and health probes. */
    @Bean
    public GroupedOpenApi platformGroup() {
        return GroupedOpenApi.builder()
                .group("platform")
                .pathsToMatch("/api/v1/platform/**", "/api/v1/contact", "/api/v1/health/**")
                .build();
    }
}

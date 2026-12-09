package in.fixna.platform.localboost.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class LocalProfileConfigurationTest {
    @Test
    void localUsesPersistentPostgresWithoutAutomaticFixtures() throws Exception {
        var properties = new YamlPropertySourceLoader()
                .load("local", new ClassPathResource("application-local.yml")).getFirst();
        assertThat(properties.getProperty("spring.datasource.url"))
                .isEqualTo("${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/platform_db}");
        assertThat(properties.getProperty("spring.datasource.username"))
                .isEqualTo("${DATABASE_USERNAME:${POSTGRES_USER:platform_user}}");
        assertThat(properties.getProperty("spring.datasource.password"))
                .isEqualTo("${DATABASE_PASSWORD:${POSTGRES_PASSWORD:}}");
        // Consolidated local profile has no automatic test-data seeding key,
        // and no Redis autoconfigure exclusion (Redis health is disabled in
        // base application.yml via management.health.redis.enabled=false).
        assertThat(properties.containsProperty("fixna.test-data.enabled")).isFalse();
        assertThat(properties.containsProperty("spring.autoconfigure.exclude[0]")).isFalse();
        assertThat(new ClassPathResource("application-local-pg.yml").exists()).isFalse();
        assertThat(new ClassPathResource("application-local-nodocker.yml").exists()).isFalse();
        assertThat(getClass().getClassLoader().getResource(
                "in/fixna/platform/common/config/EmbeddedPostgresConfig.class")).isNull();
    }
}

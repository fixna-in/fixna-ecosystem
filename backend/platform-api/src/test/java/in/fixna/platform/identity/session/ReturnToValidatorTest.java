package in.fixna.platform.identity.session;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Open-redirect guard: only relative paths and trusted Fixna origins pass;
 * everything else collapses to "/".
 */
class ReturnToValidatorTest {

    private final ReturnToValidator validator =
            new ReturnToValidator(List.of("https://fixna.in", "http://localhost:3000"));

    @Test
    void allowsRelativePaths() {
        assertThat(validator.validate("/dashboard")).isEqualTo("/dashboard");
        assertThat(validator.validate("/products/localboost?tab=overview"))
                .isEqualTo("/products/localboost?tab=overview");
        assertThat(validator.validate("/")).isEqualTo("/");
    }

    @Test
    void allowsTrustedFixnaSubdomainsOverHttps() {
        assertThat(validator.validate("https://localboost.fixna.in/dashboard"))
                .isEqualTo("https://localboost.fixna.in/dashboard");
        assertThat(validator.validate("https://consulting.fixna.in/"))
                .isEqualTo("https://consulting.fixna.in/");
        assertThat(validator.validate("https://fixna.in/products"))
                .isEqualTo("https://fixna.in/products");
    }

    @Test
    void allowsHttpLocalhostForDevelopment() {
        assertThat(validator.validate("http://localhost:3000/dashboard"))
                .isEqualTo("http://localhost:3000/dashboard");
    }

    @Test
    void rejectsExternalAndSchemeTricks() {
        assertThat(validator.validate("https://evil.example/phish")).isEqualTo("/");
        assertThat(validator.validate("//evil.example/phish")).isEqualTo("/");
        assertThat(validator.validate("http://localboost.fixna.in/dashboard")).isEqualTo("/");
        assertThat(validator.validate("javascript:alert(1)")).isEqualTo("/");
        assertThat(validator.validate("/\\evil.example")).isEqualTo("/");
        assertThat(validator.validate("https://fixna.in.evil.example/")).isEqualTo("/");
        assertThat(validator.validate("not-a-url")).isEqualTo("/");
        assertThat(validator.validate(null)).isEqualTo("/");
        assertThat(validator.validate("")).isEqualTo("/");
    }
}

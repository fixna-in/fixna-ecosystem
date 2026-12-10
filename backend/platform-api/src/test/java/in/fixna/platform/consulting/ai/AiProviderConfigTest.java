package in.fixna.platform.consulting.ai;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression guard for the 2026-12-10 boot crash: {@code AiProviderConfig}
 * declared {@code aiProvider(MockAiProvider)} while {@code MockAiProvider}
 * is (deliberately) not a Spring bean, so context refresh failed with
 * "No qualifying bean of type MockAiProvider available". The factory must
 * construct the mock itself — no bean parameter, no Spring context needed.
 */
class AiProviderConfigTest {

    @Test
    void aiProviderFactoryReturnsMockWithoutSpringContext() {
        AiProvider provider = new AiProviderConfig().aiProvider();

        assertThat(provider).isInstanceOf(MockAiProvider.class);
    }

    @Test
    void mockAiProviderIsNotASpringComponent() {
        // If @Component is ever re-added, the component-scanned mock bean and
        // the @Bean("consultingAiProvider") factory bean would both be
        // AiProvider candidates again ("expected single matching bean but
        // found 2" in AiAssistantApplicationService).
        assertThat(MockAiProvider.class.getAnnotations())
                .extracting(a -> a.annotationType().getSimpleName())
                .doesNotContain("Component", "Service", "Repository");
    }
}

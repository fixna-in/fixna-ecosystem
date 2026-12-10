package in.fixna.platform.consulting.ai;

import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiProviderConfig {

        @Primary
    @Bean("consultingAiProvider")
    public AiProvider aiProvider(MockAiProvider mockAiProvider) {
        return mockAiProvider;
    }
}

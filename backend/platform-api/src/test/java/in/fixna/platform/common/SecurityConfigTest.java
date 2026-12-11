package in.fixna.platform.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Guardrail: the consolidated app must expose exactly one SecurityFilterChain
 * bean (the per-API chains must not be copied in alongside it).
 */
class SecurityConfigTest {

    @Test
    void exactlyOneSecurityFilterChainBean() throws Exception {
        Class<?> cfg = Class.forName("in.fixna.platform.common.config.SecurityConfig");
        assertThat(cfg.isAnnotationPresent(Configuration.class)).isTrue();
        long chainMethods = 0;
        for (Method m : cfg.getDeclaredMethods()) {
            if (m.getReturnType() == SecurityFilterChain.class) {
                chainMethods++;
            }
        }
        assertThat(chainMethods).isEqualTo(1);
    }
}

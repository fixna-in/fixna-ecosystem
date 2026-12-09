package in.fixna.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Consolidated Fixna platform-api — the single deployable Spring Boot
 * application hosting all product modules (identity, localboost, consulting,
 * hospitality, websiteaudit, invoiceassistant) in one JVM.
 *
 * <p>Scheduling is enabled exactly once here; product job workers register
 * their own {@code @Scheduled} methods during module migration.
 */
@SpringBootApplication(
    exclude = UserDetailsServiceAutoConfiguration.class,
    nameGenerator = org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator.class
)
@EnableJpaRepositories(
    basePackages = "in.fixna.platform",
    nameGenerator = org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator.class
)
@EntityScan(basePackages = "in.fixna.platform")
@EnableTransactionManagement
@EnableScheduling
public class PlatformApplication {
    public static void main(String[] args) {
        SpringApplication.run(PlatformApplication.class, args);
    }
}

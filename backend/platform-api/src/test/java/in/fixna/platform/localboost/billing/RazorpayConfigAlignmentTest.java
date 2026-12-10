package in.fixna.platform.localboost.billing;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the historical Razorpay prefix mismatch: {@code application.yml}
 * defined {@code fixna.razorpay.*} while {@link RazorpayPaymentProvider}
 * injects {@code ${razorpay.*}}, so keys were silently empty. The YAML now
 * defines both (canonical {@code fixna.razorpay.*} from env, aliased to
 * {@code razorpay.*}); this test fails if either side drifts.
 */
class RazorpayConfigAlignmentTest {

    @Test
    void applicationYmlDefinesCanonicalAndAliasKeys() throws Exception {
        String yml = Files.readString(resourcesFile("application.yml"));
        for (String key : new String[] {"key-id", "key-secret", "webhook-secret"}) {
            assertThat(yml).contains("    " + key + ": ${FIXNA_RAZORPAY_");
            assertThat(yml).contains("${fixna.razorpay." + key + ":}");
        }
        assertThat(yml).contains("free: ${FIXNA_RAZORPAY_PLAN_FREE:}");
        assertThat(yml).contains("${fixna.razorpay.plan.free:}");
        assertThat(yml).contains("${fixna.razorpay.plan.starter:}");
        assertThat(yml).contains("${fixna.razorpay.plan.growth:}");
    }

    @Test
    void providerInjectsAliasedKeys() throws Exception {
        String source = Files.readString(sourceFile("localboost/billing/RazorpayPaymentProvider.java"));
        assertThat(source).contains("@Value(\"${razorpay.key-id:}\")");
        assertThat(source).contains("@Value(\"${razorpay.key-secret:}\")");
        assertThat(source).contains("@Value(\"${razorpay.webhook-secret:}\")");
        assertThat(source).contains("@Value(\"${razorpay.plan.free:}\")");
        assertThat(source).contains("@Value(\"${razorpay.plan.starter:}\")");
        assertThat(source).contains("@Value(\"${razorpay.plan.growth:}\")");
    }

    private static Path resourcesFile(String relative) {
        Path module = Path.of("").toAbsolutePath();
        Path direct = module.resolve("src").resolve("main").resolve("resources").resolve(relative);
        if (Files.exists(direct)) {
            return direct;
        }
        return module.resolve("backend").resolve("platform-api")
                .resolve("src").resolve("main").resolve("resources").resolve(relative);
    }

    private static Path sourceFile(String relative) {
        Path module = Path.of("").toAbsolutePath();
        Path direct = module.resolve("src").resolve("main").resolve("java").resolve("in").resolve("fixna")
                .resolve("platform").resolve(relative.replace("/", java.io.File.separator));
        if (Files.exists(direct)) {
            return direct;
        }
        return module.resolve("backend").resolve("platform-api")
                .resolve("src").resolve("main").resolve("java").resolve("in").resolve("fixna")
                .resolve("platform").resolve(relative.replace("/", java.io.File.separator));
    }
}

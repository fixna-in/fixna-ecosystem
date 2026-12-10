package in.fixna.platform.common.observability;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consolidated health/readiness surface. Preserves the paths the Docker
 * healthcheck and Render blueprint already use (/api/v1/health,
 * /api/v1/health/ready); detailed component health stays on Actuator
 * (/actuator/health) so public probes expose only UP/DOWN.
 */
@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "platform")
public class HealthController {

    public record HealthResponse(String status, String service, String version) {}

    @GetMapping
    public ResponseEntity<HealthResponse> health() {
        return ResponseEntity.ok(new HealthResponse("UP", "fixna-platform-api", "1.0.0"));
    }

    @GetMapping("/ready")
    public ResponseEntity<Void> ready() {
        return ResponseEntity.ok().build();
    }
}

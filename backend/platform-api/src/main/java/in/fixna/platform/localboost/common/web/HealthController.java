package in.fixna.platform.localboost.common.web;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.localboost.common.observability.PlatformHealthService;
import in.fixna.platform.localboost.common.observability.dto.PlatformHealthResponse;
import io.swagger.v3.oas.annotations.Operation;

/**
 * Aggregated LocalBoost module health for operators. The canonical public
 * probe {@code GET /api/v1/health} is served by platform-api's shared
 * {@code common.observability.HealthController} (consolidation: one probe
 * surface); component-level detail for this module stays here and on
 * Actuator. See API_COMPATIBILITY_REPORT.md.
 */
@RestController
@RequestMapping("/api/v1/localboost/health")
@Tag(name = "localboost")
public class HealthController {

    private final PlatformHealthService platformHealthService;

    public HealthController(PlatformHealthService platformHealthService) {
        this.platformHealthService = platformHealthService;
    }

    @Operation(summary = "Aggregated health â€” overall status, components, version, deployedAt")
    @GetMapping
    public ResponseEntity<PlatformHealthResponse> health() {
        PlatformHealthResponse body = platformHealthService.snapshot();
        HttpStatus status = platformHealthService.isHealthy()
                ? HttpStatus.OK
                : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(body);
    }
}

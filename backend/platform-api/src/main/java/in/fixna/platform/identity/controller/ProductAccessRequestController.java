package in.fixna.platform.identity.controller;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.common.web.FixnaException;
import in.fixna.platform.identity.dto.ProductDiscoveryDtos;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.ProductAccessRequestService;
import lombok.RequiredArgsConstructor;

/**
 * Request Assistance endpoints ({@code /api/v1/platform/product-access-requests}).
 * Authentication required; the owning user is always derived from the central
 * session. A filled honeypot field is silently accepted with 202 (no row is
 * written) so bots learn nothing. Status changes are operator-controlled and
 * deliberately not exposed in v1.
 */
@RestController
@RequestMapping("/api/v1/platform/product-access-requests")
@RequiredArgsConstructor
@Tag(name = "platform")
public class ProductAccessRequestController {

    private final ProductAccessRequestService service;
    private final UserRepository users;
    private final CurrentUserResolver currentUser;

    @PostMapping
    public ResponseEntity<ProductDiscoveryDtos.AccessRequestResponse> submit(
            @Valid @RequestBody ProductDiscoveryDtos.CreateAccessRequest request,
            Authentication authentication) {
        UUID userId = currentUser.requireUserId(authentication);
        if (request.getWebsite() != null && !request.getWebsite().isBlank()) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).build();
        }
        User user = users.findById(userId)
                .orElseThrow(() -> new FixnaException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED,
                        "Authentication required"));
        var created = service.submit(userId, user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{requestId}")
    public ProductDiscoveryDtos.AccessRequestResponse getOwn(
            Authentication authentication, @PathVariable UUID requestId) {
        UUID userId = currentUser.requireUserId(authentication);
        return service.getOwn(userId, requestId);
    }
}

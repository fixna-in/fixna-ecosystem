package in.fixna.platform.identity.controller;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import in.fixna.platform.identity.dto.ProductDiscoveryDtos;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.ProductAccessService;
import in.fixna.platform.identity.service.ProductDiscoveryService;
import lombok.RequiredArgsConstructor;

/**
 * Product discovery + per-user access state
 * ({@code /api/v1/platform/products/**}).
 *
 * <p>Discovery reads are public (registry display fields only). The access
 * read requires authentication but never treats "authenticated without
 * product access" as an error — it returns the explicit access-state model
 * with HTTP 200 so shells can render landing/discovery UI. Controllers stay
 * thin; all rules live in services.
 */
@RestController
@RequestMapping("/api/v1/platform/products")
@RequiredArgsConstructor
@Tag(name = "platform")
public class ProductDiscoveryController {

    private final ProductDiscoveryService discovery;
    private final ProductAccessService accessState;
    private final UserRepository users;
    private final CurrentUserResolver currentUser;

    @GetMapping
    public List<ProductDiscoveryDtos.ProductSummary> list() {
        return discovery.listProducts();
    }

    @GetMapping("/{productCode}")
    public ProductDiscoveryDtos.ProductSummary get(@PathVariable String productCode) {
        return discovery.getProduct(productCode);
    }

    @GetMapping("/{productCode}/access")
    public ProductDiscoveryDtos.ProductAccessState access(
            Authentication authentication,
            @PathVariable String productCode,
            @RequestParam(required = false) UUID tenantId) {
        UUID userId = currentUser.requireUserId(authentication);
        var user = users.findById(userId).orElse(null);
        return accessState.accessFor(userId, user, productCode, tenantId);
    }
}

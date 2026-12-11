package in.fixna.platform.identity.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.identity.dto.ProductDiscoveryDtos;
import in.fixna.platform.identity.model.CentralProduct;
import in.fixna.platform.identity.repository.CentralProductRepository;

/**
 * Public product discovery over the central registry
 * ({@code platform.products}). Only ACTIVE products and discovery-safe
 * display fields are exposed; no tenant or user data ever leaves here.
 */
@Service
public class ProductDiscoveryService {

    private final CentralProductRepository products;
    private final CentralAccessService access;

    public ProductDiscoveryService(CentralProductRepository products, CentralAccessService access) {
        this.products = products;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<ProductDiscoveryDtos.ProductSummary> listProducts() {
        return products.findByStatusOrderBySortOrderAscProductCodeAsc(CentralProduct.STATUS_ACTIVE)
                .stream()
                .map(ProductDiscoveryDtos.ProductSummary::of)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDiscoveryDtos.ProductSummary getProduct(String productCode) {
        return ProductDiscoveryDtos.ProductSummary.of(access.requireProduct(productCode));
    }
}

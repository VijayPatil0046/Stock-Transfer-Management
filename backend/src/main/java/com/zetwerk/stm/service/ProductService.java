package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.Product;
import com.zetwerk.stm.dto.ProductDtos.CreateProductRequest;
import com.zetwerk.stm.dto.ProductDtos.ProductResponse;
import com.zetwerk.stm.dto.ProductDtos.UpdateProductRequest;
import com.zetwerk.stm.exception.ApiException;
import com.zetwerk.stm.exception.ErrorCode;
import com.zetwerk.stm.repository.ProductRepository;
import com.zetwerk.stm.security.AuthenticatedUser;
import com.zetwerk.stm.security.CurrentUserService;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;

    public ProductService(
            ProductRepository productRepository,
            CurrentUserService currentUserService,
            AuditService auditService) {
        this.productRepository = productRepository;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts(String q) {
        List<Product> products = (q == null || q.isBlank())
                ? productRepository.findAllByOrderBySkuAsc()
                : productRepository.searchByQuery(q.trim());
        return products.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(UUID id) {
        return toResponse(requireProduct(id));
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest req) {
        currentUserService.requireAdmin();
        String sku = normalizeSku(req.sku());
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Product SKU already exists: " + sku);
        }

        Product product = new Product();
        product.setSku(sku);
        product.setName(req.name().trim());
        product.setUnit(normalizeUnit(req.unit()));

        ProductResponse response = toResponse(productRepository.save(product));
        auditService.record(currentUserService.requireUser(), "PRODUCT_CREATED", "PRODUCT", response.id(), "Created SKU " + response.sku());
        return response;
    }

    @Transactional
    public ProductResponse updateProduct(UUID id, UpdateProductRequest req) {
        currentUserService.requireAdmin();
        Product product = requireProduct(id);
        String sku = normalizeSku(req.sku());
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_CODE, "Product SKU already exists: " + sku);
        }

        product.setSku(sku);
        product.setName(req.name().trim());
        product.setUnit(normalizeUnit(req.unit()));

        ProductResponse response = toResponse(productRepository.save(product));
        auditService.record(currentUserService.requireUser(), "PRODUCT_UPDATED", "PRODUCT", response.id(), "Updated SKU " + response.sku());
        return response;
    }

    public Product requireProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.PRODUCT_NOT_FOUND,
                        "Product not found: " + id));
    }

    private String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeUnit(String unit) {
        return (unit == null || unit.isBlank()) ? "pcs" : unit.trim();
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getUnit(), p.getCreatedAt());
    }
}

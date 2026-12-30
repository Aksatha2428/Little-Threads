package com.kidswear.catalog.service;

import com.kidswear.catalog.dto.ProductVariantRequest;
import com.kidswear.catalog.entity.Product;
import com.kidswear.catalog.entity.ProductVariant;
import com.kidswear.catalog.repository.ProductRepository;
import com.kidswear.catalog.repository.ProductVariantRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// @Service marks this class as the business logic layer for ProductVariant SKUs.
@Service
public class ProductVariantService {

    private final ProductVariantRepository productVariantRepository;
    private final ProductRepository productRepository;

    // Constructor injection for both repositories so we can manage variants and validate parent products.
    public ProductVariantService(
            ProductVariantRepository productVariantRepository,
            ProductRepository productRepository) {
        this.productVariantRepository = productVariantRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductVariant> getVariantsByProductId(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new IllegalArgumentException("Product not found with id: " + productId);
        }
        return productVariantRepository.findByProductId(productId);
    }

    @Transactional(readOnly = true)
    public ProductVariant getVariantById(Long id) {
        return productVariantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product variant not found with id: " + id));
    }

    @Transactional
    public ProductVariant createVariant(Long productId, ProductVariantRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + productId));

        if (productVariantRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new IllegalArgumentException("Product variant already exists with sku: " + request.sku());
        }

        ProductVariant variant = new ProductVariant(
                product,
                request.sku(),
                request.size(),
                request.color(),
                request.retailPrice(),
                request.b2bBulkPrice(),
                request.minB2bQty(),
                request.imageUrl()
        );
        return productVariantRepository.save(variant);
    }

    @Transactional
    public ProductVariant updateVariant(Long id, ProductVariantRequest request) {
        ProductVariant existing = getVariantById(id);

        if (request.sku() != null && !existing.getSku().equalsIgnoreCase(request.sku())
                && productVariantRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new IllegalArgumentException("Product variant already exists with sku: " + request.sku());
        }

        if (request.sku() != null) {
            existing.setSku(request.sku());
        }
        if (request.size() != null) {
            existing.setSize(request.size());
        }
        if (request.color() != null) {
            existing.setColor(request.color());
        }
        if (request.retailPrice() != null) {
            existing.setRetailPrice(request.retailPrice());
        }
        if (request.b2bBulkPrice() != null) {
            existing.setB2bBulkPrice(request.b2bBulkPrice());
        }
        if (request.minB2bQty() != null) {
            existing.setMinB2bQty(request.minB2bQty());
        }
        if (request.imageUrl() != null) {
            existing.setImageUrl(request.imageUrl());
        }

        return productVariantRepository.save(existing);
    }

    @Transactional
    public void deleteVariant(Long id) {
        if (!productVariantRepository.existsById(id)) {
            throw new IllegalArgumentException("Product variant not found with id: " + id);
        }
        productVariantRepository.deleteById(id);
    }
}

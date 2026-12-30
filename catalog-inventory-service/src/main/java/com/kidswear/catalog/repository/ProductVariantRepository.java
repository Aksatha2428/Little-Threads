package com.kidswear.catalog.repository;

import com.kidswear.catalog.entity.ProductVariant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data JPA repository for CRUD and SKU lookup queries on product_variants.
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    // Lists all size/color variants belonging to a specific parent product.
    List<ProductVariant> findByProductId(Long productId);

    // Looks up a single variant by its unique SKU code.
    Optional<ProductVariant> findBySku(String sku);

    // Checks if a SKU already exists (case-insensitive) to prevent duplicates.
    boolean existsBySkuIgnoreCase(String sku);
}

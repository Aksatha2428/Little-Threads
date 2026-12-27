package com.kidswear.catalog.dto;

import java.math.BigDecimal;

// DTO for creating or updating a ProductVariant SKU (excludes auto-generated id and createdAt).
public record ProductVariantRequest(
        Long productId,
        String sku,
        String size,
        String color,
        BigDecimal retailPrice,
        BigDecimal b2bBulkPrice,
        Integer minB2bQty,
        String imageUrl
) {
}

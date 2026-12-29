package com.ecommerce.orders.dto.response;

import java.math.BigDecimal;

public record SkuInventoryResponse(
        Long skuId,
        Long productId,
        String skuCode,
        String productName,
        String size,
        String color,
        BigDecimal retailPrice,
        BigDecimal b2bBulkPrice,
        Integer minB2bQty,
        Integer availableQuantity,
        Integer reservedQuantity
) {
}

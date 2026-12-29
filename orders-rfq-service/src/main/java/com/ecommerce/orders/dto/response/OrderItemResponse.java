package com.ecommerce.orders.dto.response;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long itemId,
        Long productId,
        Long skuId,
        String skuCode,
        String productName,
        String size,
        String color,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}

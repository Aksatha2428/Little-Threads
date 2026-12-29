package com.ecommerce.orders.dto.response;

import com.ecommerce.orders.enums.OrderStatus;
import com.ecommerce.orders.enums.OrderType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(
        Long orderId,
        String userId,
        String orderNumber,
        OrderType orderType,
        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        BigDecimal advancePaid,
        BigDecimal balanceDue,
        OrderStatus status,
        String shippingAddress,
        String notes,
        Long rfqId,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<OrderItemResponse> items
) {
}

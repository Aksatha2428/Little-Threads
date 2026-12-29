package com.ecommerce.orders.dto.response;

import com.ecommerce.orders.enums.OrderStatus;

import java.time.OffsetDateTime;

public record TrackingEventResponse(
        Long trackingId,
        Long orderId,
        OrderStatus stage,
        String location,
        String trackingNumber,
        String remarks,
        String updatedBy,
        OffsetDateTime createdAt
) {
}

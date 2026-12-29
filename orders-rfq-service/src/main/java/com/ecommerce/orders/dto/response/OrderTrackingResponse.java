package com.ecommerce.orders.dto.response;

import com.ecommerce.orders.enums.OrderStatus;
import com.ecommerce.orders.enums.OrderType;

import java.util.List;

public record OrderTrackingResponse(
        Long orderId,
        String orderNumber,
        OrderType orderType,
        OrderStatus currentStatus,
        List<OrderStatus> stagesTimeline,
        List<TrackingEventResponse> events
) {
}

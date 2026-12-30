package com.ecommerce.orders.dto.request;

import com.ecommerce.orders.enums.OrderStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTrackingStageRequest(
        @NotNull(message = "stage is required")
        OrderStatus stage,

        @Size(max = 150, message = "location must be at most 150 characters")
        String location,

        @Size(max = 100, message = "trackingNumber must be at most 100 characters")
        String trackingNumber,

        @NotBlank(message = "remarks is required")
        @Size(max = 500, message = "remarks must be at most 500 characters")
        String remarks
) {
}

package com.ecommerce.orders.dto.request;

import com.ecommerce.orders.enums.OrderType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CheckoutRequest(
        OrderType orderType,

        @NotEmpty(message = "At least one item is required for checkout")
        @Valid
        List<CheckoutItemRequest> items,

        @Size(max = 500, message = "shippingAddress must be at most 500 characters")
        String shippingAddress,

        @Size(max = 500, message = "notes must be at most 500 characters")
        String notes
) {
}

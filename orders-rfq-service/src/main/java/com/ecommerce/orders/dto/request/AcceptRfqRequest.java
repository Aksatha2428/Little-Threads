package com.ecommerce.orders.dto.request;

import jakarta.validation.constraints.Size;

public record AcceptRfqRequest(
        @Size(max = 500)
        String shippingAddress,

        @Size(max = 500)
        String notes
) {
}

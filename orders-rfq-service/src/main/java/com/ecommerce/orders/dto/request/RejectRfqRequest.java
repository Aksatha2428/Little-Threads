package com.ecommerce.orders.dto.request;

import jakarta.validation.constraints.Size;

public record RejectRfqRequest(
        @Size(max = 500)
        String reason
) {
}

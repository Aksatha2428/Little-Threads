package com.ecommerce.orders.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateRfqRequest(
        @NotBlank(message = "title is required")
        @Size(max = 150)
        String title,

        @NotBlank(message = "garmentType is required")
        @Size(max = 100)
        String garmentType,

        @NotBlank(message = "fabric is required")
        @Size(max = 100)
        String fabric,

        @NotBlank(message = "colors is required")
        @Size(max = 200)
        String colors,

        @NotBlank(message = "sizeBreakdown is required")
        @Size(max = 1000)
        String sizeBreakdown,

        @Size(max = 500)
        String logoUrl,

        @Size(max = 500)
        String designFileUrl,

        @NotNull(message = "quantity is required")
        @Positive(message = "quantity must be greater than zero")
        Integer quantity,

        @DecimalMin(value = "0.01", message = "targetUnitPrice must be positive")
        BigDecimal targetUnitPrice,

        @Size(max = 1000)
        String customerNotes
) {
}

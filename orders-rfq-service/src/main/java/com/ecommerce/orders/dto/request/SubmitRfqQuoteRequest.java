package com.ecommerce.orders.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SubmitRfqQuoteRequest(
        @NotNull(message = "quotedUnitPrice is required")
        @DecimalMin(value = "0.01", message = "quotedUnitPrice must be greater than 0")
        BigDecimal quotedUnitPrice,

        @NotNull(message = "quotedTaxRate is required")
        @DecimalMin(value = "0.00", message = "quotedTaxRate cannot be negative")
        @DecimalMax(value = "100.00", message = "quotedTaxRate cannot exceed 100")
        BigDecimal quotedTaxRate,

        @NotNull(message = "advancePercentage is required")
        @DecimalMin(value = "0.00", message = "advancePercentage cannot be negative")
        @DecimalMax(value = "100.00", message = "advancePercentage cannot exceed 100")
        BigDecimal advancePercentage,

        @NotNull(message = "estimatedLeadDays is required")
        @Positive(message = "estimatedLeadDays must be greater than zero")
        Integer estimatedLeadDays,

        @NotNull(message = "validUntil is required")
        @FutureOrPresent(message = "validUntil must be today or in the future")
        LocalDate validUntil,

        @Size(max = 1000)
        String adminNotes
) {
}

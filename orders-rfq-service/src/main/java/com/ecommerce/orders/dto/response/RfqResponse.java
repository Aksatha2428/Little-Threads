package com.ecommerce.orders.dto.response;

import com.ecommerce.orders.enums.RfqStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record RfqResponse(
        Long rfqId,
        String rfqNumber,
        String userId,
        String title,
        String garmentType,
        String fabric,
        String colors,
        String sizeBreakdown,
        String logoUrl,
        String designFileUrl,
        Integer quantity,
        BigDecimal targetUnitPrice,
        String customerNotes,
        BigDecimal quotedUnitPrice,
        BigDecimal quotedTaxRate,
        BigDecimal quotedSubtotal,
        BigDecimal quotedTaxAmount,
        BigDecimal quotedTotalAmount,
        BigDecimal advancePercentage,
        BigDecimal requiredAdvanceAmount,
        Integer estimatedLeadDays,
        LocalDate validUntil,
        String adminNotes,
        RfqStatus status,
        Long convertedOrderId,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

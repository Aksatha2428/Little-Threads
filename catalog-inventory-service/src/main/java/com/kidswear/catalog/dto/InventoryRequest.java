package com.kidswear.catalog.dto;

// DTO for updating stock quantities and low-stock threshold on an Inventory record.
public record InventoryRequest(
        Integer availableQuantity,
        Integer reservedQuantity,
        Integer lowStockThreshold
) {
}

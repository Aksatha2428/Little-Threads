package com.kidswear.catalog.dto;

// DTO for adding a variant SKU to a cart or updating an existing cart item's quantity.
public record CartItemRequest(
        Long variantId,
        Integer quantity
) {
}

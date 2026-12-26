package com.kidswear.catalog.dto;

// DTO for creating or updating a Product from an API request.
// We accept just "categoryId" instead of a full Category object so the client only sends
// a simple number (e.g., 1), and the Service layer safely looks up the Category in the database.
// Auto-generated fields (id, createdAt, updatedAt) are excluded because the backend manages them.
public record ProductRequest(
        Long categoryId,
        String name,
        String description,
        String brand,
        String fabric,
        String genderGroup,
        Boolean isActive
) {
}

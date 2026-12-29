package com.ecommerce.orders.dto.response;

public record FileUploadResponse(
        String fileName,
        String fileUrl,
        String contentType,
        long sizeBytes
) {
}

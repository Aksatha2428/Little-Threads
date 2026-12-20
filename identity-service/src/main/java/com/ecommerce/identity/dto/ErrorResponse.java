package com.ecommerce.identity.dto;

import java.time.Instant;

/**
 * Unified JSON error payload returned by {@link com.ecommerce.identity.exception.GlobalExceptionHandler}.
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {
}

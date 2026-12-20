package com.ecommerce.identity.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body containing a refresh token (used by refresh and logout endpoints).
 */
public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
) {
}

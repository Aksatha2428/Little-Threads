package com.ecommerce.identity.dto;

/**
 * Standard authentication response carrying the signed access token, refresh token, and user summary.
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserSummaryResponse user
) {
    public AuthResponse(String accessToken, String refreshToken, long expiresIn, UserSummaryResponse user) {
        this(accessToken, refreshToken, "Bearer", expiresIn, user);
    }
}

package com.ecommerce.identity.dto;

import com.ecommerce.identity.entity.AuthProvider;
import com.ecommerce.identity.entity.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * Safe public projection of a {@link com.ecommerce.identity.entity.User} without password hash.
 */
public record UserSummaryResponse(
        UUID id,
        String fullName,
        String email,
        Role role,
        AuthProvider provider,
        boolean enabled,
        Instant createdAt,
        B2BProfileResponse b2bProfile
) {
}

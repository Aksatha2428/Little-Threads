package com.ecommerce.identity.dto;

import com.ecommerce.identity.entity.Role;
import java.util.UUID;

/**
 * Safe user projection returned by {@code /me} and {@code /admin/users} without exposing password hashes.
 */
public record UserResponseDTO(UUID id, String email, Role role) {
}

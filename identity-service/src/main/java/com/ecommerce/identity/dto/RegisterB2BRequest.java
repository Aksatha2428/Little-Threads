package com.ecommerce.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body for B2B merchant registration ({@code POST /api/v1/auth/register-b2b}).
 */
public record RegisterB2BRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 150, message = "Full name must not exceed 150 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 180, message = "Email must not exceed 180 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password,

        @NotBlank(message = "Company name is required")
        @Size(max = 200, message = "Company name must not exceed 200 characters")
        String companyName,

        @NotBlank(message = "GSTIN is required")
        @Pattern(
                regexp = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$",
                message = "GSTIN must be a valid 15-character Indian GST number"
        )
        String gstin,

        @NotBlank(message = "Billing address is required")
        @Size(max = 500, message = "Billing address must not exceed 500 characters")
        String billingAddress,

        @NotBlank(message = "State code is required")
        @Size(max = 10, message = "State code must not exceed 10 characters")
        String stateCode
) {
}

package com.ecommerce.orders.service;

import java.util.Locale;

public record UserContext(String userId, String role) {

    public String normalizedRole() {
        if (role == null || role.isBlank()) {
            return "B2C";
        }
        String upper = role.trim().toUpperCase(Locale.ROOT);
        return upper.startsWith("ROLE_") ? upper.substring(5) : upper;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(normalizedRole());
    }

    public boolean isB2B() {
        String r = normalizedRole();
        return "B2B".equals(r) || "BUSINESS".equals(r) || "WHOLESALE".equals(r);
    }
}

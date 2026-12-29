package com.ecommerce.orders.service;

import com.ecommerce.orders.exception.ForbiddenOperationException;
import com.ecommerce.orders.exception.UnauthorizedException;
import org.springframework.stereotype.Service;

@Service
public class RequestIdentityService {

    public UserContext resolve(String userIdHeader, String roleHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new UnauthorizedException("Missing required X-User-Id header");
        }
        String userId = userIdHeader.trim();
        if (userId.length() > 64) {
            throw new UnauthorizedException("X-User-Id exceeds maximum length of 64 characters");
        }
        String role = (roleHeader == null || roleHeader.isBlank()) ? "B2C" : roleHeader.trim();
        return new UserContext(userId, role);
    }

    public void requireAdmin(UserContext user) {
        if (!user.isAdmin()) {
            throw new ForbiddenOperationException("Admin role is required for this operation");
        }
    }

    public void requireOwnerOrAdmin(UserContext user, String resourceOwnerId) {
        if (!user.isAdmin() && !user.userId().equals(resourceOwnerId)) {
            throw new ForbiddenOperationException("You do not have permission to access this resource");
        }
    }
}

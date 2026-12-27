package com.ecommerce.identity.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * In-memory revocation list for logged-out JWTs until their natural expiration.
 * (Can be backed by Redis when scaling across multiple identity-service instances.)
 */
@Service
public class TokenBlacklistService {

    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    /**
     * Marks a JWT as revoked until {@code expiresAt}.
     */
    public void revoke(String token, Instant expiresAt) {
        purgeExpired();
        Instant expiry = expiresAt != null ? expiresAt : Instant.now().plusSeconds(3600);
        revokedTokens.put(token, expiry);
    }

    /**
     * Returns {@code true} if the token has been revoked and has not yet expired.
     */
    public boolean isRevoked(String token) {
        Instant expiry = revokedTokens.get(token);
        if (expiry == null) {
            return false;
        }
        if (expiry.isBefore(Instant.now())) {
            revokedTokens.remove(token);
            return false;
        }
        return true;
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        revokedTokens.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
    }
}

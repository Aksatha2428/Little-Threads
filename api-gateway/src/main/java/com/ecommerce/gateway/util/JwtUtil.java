package com.ecommerce.gateway.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Utility for validating and extracting claims from JWT access tokens.
 */
@Component
public class JwtUtil {

    private final SecretKey signingKey;

    public JwtUtil(@Value("${jwt.secret:little-threads-super-secret-key-2026-change-in-prod}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Validates the token signature and expiration.
     *
     * @param token raw JWT string without the Bearer prefix
     * @return true if valid and not expired, false otherwise
     */
    public boolean validateToken(String token) {
        try {
            Claims claims = extractClaims(token);
            Date expiration = claims.getExpiration();
            return expiration == null || expiration.after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Parses and returns all claims from a signed JWT.
     */
    public Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Extracts the user identifier from the {@code userId} claim, falling back to {@code sub}.
     */
    public String extractUserId(String token) {
        Claims claims = extractClaims(token);
        Object userId = claims.get("userId");
        return userId != null ? String.valueOf(userId) : claims.getSubject();
    }

    /**
     * Extracts the optional {@code role} claim from the token.
     */
    public String extractRole(String token) {
        Object role = extractClaims(token).get("role");
        return role != null ? String.valueOf(role) : null;
    }
}

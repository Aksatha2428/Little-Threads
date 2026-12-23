package com.ecommerce.gateway.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "little-threads-test-secret-key-at-least-32-bytes";
    private JwtUtil jwtUtil;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET);
        signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void validateToken_returnsTrueForValidToken() {
        String token = Jwts.builder()
                .subject("user-123")
                .claim("userId", "42")
                .claim("role", "BUYER")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey)
                .compact();

        assertTrue(jwtUtil.validateToken(token));
        assertEquals("42", jwtUtil.extractUserId(token));
        assertEquals("BUYER", jwtUtil.extractRole(token));
    }

    @Test
    void validateToken_returnsFalseForExpiredToken() {
        String token = Jwts.builder()
                .subject("user-123")
                .expiration(new Date(System.currentTimeMillis() - 10_000))
                .signWith(signingKey)
                .compact();

        assertFalse(jwtUtil.validateToken(token));
    }

    @Test
    void validateToken_returnsFalseForTamperedToken() {
        assertFalse(jwtUtil.validateToken("invalid.jwt.token"));
    }
}

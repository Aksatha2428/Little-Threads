package com.ecommerce.identity.service;

import com.ecommerce.identity.entity.AuthProvider;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();

        jwtService = new JwtService(
                (RSAPrivateKey) keyPair.getPrivate(),
                (RSAPublicKey) keyPair.getPublic(),
                "http://localhost:8081",
                "test-key-1",
                900_000L
        );

        user = new User();
        user.setId(UUID.randomUUID());
        user.setFullName("Aarav Sharma");
        user.setEmail("aarav@littlethreads.com");
        user.setRole(Role.B2B);
        user.setProvider(AuthProvider.LOCAL);
    }

    @Test
    void generateAndValidateToken_containsExpectedClaims() {
        String token = jwtService.generateAccessToken(user);

        assertTrue(jwtService.validateToken(token));
        Claims claims = jwtService.extractAllClaims(token);

        assertEquals(user.getEmail(), claims.getSubject());
        assertEquals(user.getId().toString(), claims.get("userId", String.class));
        assertEquals(List.of("B2B"), jwtService.extractRoles(token));
        assertEquals("B2B", claims.get("role", String.class));
        assertEquals("LOCAL", claims.get("provider", String.class));
        assertEquals("http://localhost:8081", claims.getIssuer());
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void validateToken_returnsFalseForInvalidToken() {
        assertFalse(jwtService.validateToken("not.a.valid.jwt"));
    }
}

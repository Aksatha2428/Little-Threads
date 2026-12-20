package com.ecommerce.identity.service;

import com.ecommerce.identity.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/**
 * Signs and verifies RS256 JWT access tokens containing user identity and role claims.
 */
@Service
public class JwtService {

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;
    private final String issuer;
    private final String keyId;
    private final long accessTokenExpirationMs;

    public JwtService(
            RSAPrivateKey privateKey,
            RSAPublicKey publicKey,
            @Value("${jwt.issuer:http://localhost:8081}") String issuer,
            @Value("${jwt.key-id:little-threads-key-1}") String keyId,
            @Value("${jwt.access-token-expiration-ms:900000}") long accessTokenExpirationMs
    ) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
        this.issuer = issuer;
        this.keyId = keyId;
        this.accessTokenExpirationMs = accessTokenExpirationMs;
    }

    /**
     * Generates a signed RS256 access token with {@code sub}, {@code userId}, {@code roles},
     * {@code role}, {@code provider}, {@code iat}, and {@code exp} claims.
     */
    public String generateAccessToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(accessTokenExpirationMs);
        String roleName = user.getRole().name();

        return Jwts.builder()
                .header()
                    .keyId(keyId)
                    .and()
                .issuer(issuer)
                .subject(user.getEmail())
                .claim("userId", user.getId().toString())
                .claim("roles", List.of(roleName))
                .claim("role", roleName)
                .claim("provider", user.getProvider().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return claims.getExpiration() != null && claims.getExpiration().after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractUserId(String token) {
        return extractAllClaims(token).get("userId", String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        Object roles = extractAllClaims(token).get("roles");
        if (roles instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        String singleRole = extractAllClaims(token).get("role", String.class);
        return singleRole != null ? List.of(singleRole) : List.of();
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationMs / 1000L;
    }

    public String getKeyId() {
        return keyId;
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }
}

package com.ecommerce.identity.service;

import com.ecommerce.identity.entity.RefreshToken;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Production-grade refresh token manager supporting:
 * <ul>
 *   <li>32-byte {@link SecureRandom} opaque token generation</li>
 *   <li>SHA-256 hex digest persistence (raw tokens are never stored in PostgreSQL)</li>
 *   <li>Single-use token rotation</li>
 *   <li>Automatic reuse detection that revokes all active tokens for the compromised user</li>
 * </ul>
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpirationMs;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.refresh-expiration-ms:604800000}") long refreshExpirationMs
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    /**
     * Generates a 32-byte URL-safe Base64 opaque token, persists its SHA-256 hex hash,
     * and returns the raw token to the caller.
     */
    @Transactional
    public String createRefreshToken(User user) {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken entity = new RefreshToken();
        entity.setTokenHash(sha256Hex(rawToken));
        entity.setUser(user);
        entity.setExpiresAt(Instant.now().plusMillis(refreshExpirationMs));
        entity.setRevoked(false);
        refreshTokenRepository.save(entity);

        return rawToken;
    }

    /**
     * Validates and rotates a refresh token.
     * <p>
     * Uses {@code noRollbackFor = ResponseStatusException.class} so reuse-detection and expiration
     * revocations are committed even when throwing {@code 401 Unauthorized}.
     */
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public RefreshResult rotateRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is required");
        }

        String hash = sha256Hex(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        // Reuse detection: if an already-rotated/revoked token is replayed, revoke all user sessions
        if (existing.isRevoked()) {
            refreshTokenRepository.revokeAllByUser(existing.getUser());
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token reuse detected. All sessions have been revoked."
            );
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            refreshTokenRepository.save(existing);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token has expired");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        String newRawToken = createRefreshToken(existing.getUser());
        return new RefreshResult(existing.getUser(), newRawToken);
    }

    /**
     * Revokes a single refresh token on logout if present in the database.
     */
    @Transactional
    public void revokeToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        String hash = sha256Hex(rawToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    static String sha256Hex(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }

    /**
     * Result of a successful refresh token rotation.
     */
    public record RefreshResult(User user, String newRefreshToken) {
    }
}

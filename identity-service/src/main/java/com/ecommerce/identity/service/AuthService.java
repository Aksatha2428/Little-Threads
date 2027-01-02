package com.ecommerce.identity.service;

import com.ecommerce.identity.dto.AuthResponse;
import com.ecommerce.identity.dto.LoginRequestDTO;
import com.ecommerce.identity.dto.RefreshTokenRequest;
import com.ecommerce.identity.dto.SignupRequestDTO;
import com.ecommerce.identity.dto.UserResponseDTO;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private static final String REFRESH_KEY_PREFIX = "refresh:";
    private static final Duration REFRESH_TTL = Duration.ofDays(7);

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenBlacklistService tokenBlacklistService;
    private final StringRedisTemplate redisTemplate;

    public AuthService(
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            TokenBlacklistService tokenBlacklistService,
            StringRedisTemplate redisTemplate
    ) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.tokenBlacklistService = tokenBlacklistService;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public Optional<AuthResponse> authenticate(LoginRequestDTO loginRequestDTO) {
        String normalizedEmail = loginRequestDTO.getEmail().trim().toLowerCase();
        return userService.findByEmail(normalizedEmail)
                .filter(u -> u.getPassword() != null
                        && passwordEncoder.matches(loginRequestDTO.getPassword(), u.getPassword()))
                .map(this::issueAuthResponse);
    }

    @Transactional
    public AuthResponse register(SignupRequestDTO request, Role assignedRole) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userService.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(assignedRole);

        User saved = userService.save(user);
        return issueAuthResponse(saved);
    }

    public AuthResponse refresh(RefreshTokenRequest request) {
        String token = request.refreshToken();
        if (token == null || token.isBlank() || tokenBlacklistService.isRevoked(token)) {
            throw new BadCredentialsException("Invalid or revoked refresh token");
        }
        try {
            jwtUtil.validateToken(token);
        } catch (JwtException ex) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }
        if (!jwtUtil.isRefreshToken(token)) {
            throw new BadCredentialsException("Token is not a refresh token");
        }

        String email = jwtUtil.extractEmail(token).trim().toLowerCase();
        String storedToken = redisTemplate.opsForValue().get(REFRESH_KEY_PREFIX + email);
        if (storedToken == null || !storedToken.equals(token)) {
            throw new BadCredentialsException("Refresh token is revoked or already used");
        }

        User user = userService.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("User not found"));

        return issueAuthResponse(user);
    }

    public UserResponseDTO getUserProfile(String email) {
        User user = userService.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return new UserResponseDTO(user.getId(), user.getEmail(), user.getRole());
    }

    public List<UserResponseDTO> getAllUsers() {
        return userService.findAll().stream()
                .map(u -> new UserResponseDTO(u.getId(), u.getEmail(), u.getRole()))
                .toList();
    }

    public void logout(String accessToken, String refreshToken) {
        String email = null;
        if (accessToken != null && !accessToken.isBlank()) {
            try {
                var claims = jwtUtil.extractClaims(accessToken);
                email = claims.getSubject();
                var exp = claims.getExpiration();
                tokenBlacklistService.revoke(accessToken, exp != null ? exp.toInstant() : null);
            } catch (JwtException ignored) {
                // Access token may already be expired
            }
        }
        if (email == null && refreshToken != null && !refreshToken.isBlank()) {
            try {
                email = jwtUtil.extractEmail(refreshToken);
            } catch (JwtException ignored) {
                // Ignore malformed refresh token on logout
            }
        }
        if (email != null && !email.isBlank()) {
            redisTemplate.delete(REFRESH_KEY_PREFIX + email.trim().toLowerCase());
        }
    }

    public boolean validateToken(String token) {
        if (tokenBlacklistService.isRevoked(token)) {
            return false;
        }
        try {
            jwtUtil.validateToken(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    private AuthResponse issueAuthResponse(User user) {
        String email = user.getEmail().trim().toLowerCase();
        String accessToken = jwtUtil.generateAccessToken(email, user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(email);
        redisTemplate.opsForValue().set(REFRESH_KEY_PREFIX + email, refreshToken, REFRESH_TTL);
        return new AuthResponse(accessToken, refreshToken, jwtUtil.getAccessExpirationSeconds());
    }
}

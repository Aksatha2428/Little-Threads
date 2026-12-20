package com.ecommerce.identity.service;

import com.ecommerce.identity.dto.AuthResponse;
import com.ecommerce.identity.dto.B2BProfileResponse;
import com.ecommerce.identity.dto.LoginRequest;
import com.ecommerce.identity.dto.RegisterB2BRequest;
import com.ecommerce.identity.dto.RegisterRequest;
import com.ecommerce.identity.dto.UserSummaryResponse;
import com.ecommerce.identity.entity.AuthProvider;
import com.ecommerce.identity.entity.B2BProfile;
import com.ecommerce.identity.entity.KycStatus;
import com.ecommerce.identity.entity.RefreshToken;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.exception.ApiException;
import com.ecommerce.identity.repository.B2BProfileRepository;
import com.ecommerce.identity.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core authentication business logic for registration, login, token refresh, logout, and user profile lookup.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final B2BProfileRepository b2bProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            UserRepository userRepository,
            B2BProfileRepository b2bProfileRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.b2bProfileRepository = b2bProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    /**
     * Registers a new B2C customer account with BCrypt password hashing.
     */
    @Transactional
    public AuthResponse registerB2C(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.B2C);
        user.setProvider(AuthProvider.LOCAL);
        user.setEnabled(true);

        User saved = userRepository.save(user);
        return issueTokens(saved, null);
    }

    /**
     * Registers a new B2B merchant account and linked {@link B2BProfile} with {@link KycStatus#PENDING}.
     */
    @Transactional
    public AuthResponse registerB2B(RegisterB2BRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedGstin = request.gstin().trim().toUpperCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        if (b2bProfileRepository.existsByGstin(normalizedGstin)) {
            throw new ApiException(HttpStatus.CONFLICT, "A B2B profile with this GSTIN already exists");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.B2B);
        user.setProvider(AuthProvider.LOCAL);
        user.setEnabled(true);
        User savedUser = userRepository.save(user);

        B2BProfile profile = new B2BProfile();
        profile.setUser(savedUser);
        profile.setCompanyName(request.companyName().trim());
        profile.setGstin(normalizedGstin);
        profile.setBillingAddress(request.billingAddress().trim());
        profile.setStateCode(request.stateCode().trim().toUpperCase());
        profile.setKycStatus(KycStatus.PENDING);
        B2BProfile savedProfile = b2bProfileRepository.save(profile);

        return issueTokens(savedUser, savedProfile);
    }

    /**
     * Authenticates a local user by email and password and issues new access + refresh tokens.
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is disabled");
        }
        if (user.getProvider() != AuthProvider.LOCAL || user.getPasswordHash() == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "This account uses " + user.getProvider().name() + " login. Please sign in with " + user.getProvider().name()
            );
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        B2BProfile profile = b2bProfileRepository.findByUserId(user.getId()).orElse(null);
        return issueTokens(user, profile);
    }

    /**
     * Validates and rotates the given refresh token, returning a fresh access token and refresh token.
     */
    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        RefreshToken rotated = refreshTokenService.rotateRefreshToken(refreshTokenValue);
        User user = rotated.getUser();
        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is disabled");
        }
        B2BProfile profile = b2bProfileRepository.findByUserId(user.getId()).orElse(null);
        String accessToken = jwtService.generateAccessToken(user);
        return new AuthResponse(
                accessToken,
                rotated.getToken(),
                jwtService.getAccessTokenExpirationSeconds(),
                toUserSummary(user, profile)
        );
    }

    /**
     * Revokes the given refresh token so it can no longer be used.
     */
    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenService.revokeToken(refreshTokenValue);
    }

    /**
     * Returns the current authenticated user's profile summary.
     */
    @Transactional(readOnly = true)
    public UserSummaryResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        B2BProfile profile = b2bProfileRepository.findByUserId(user.getId()).orElse(null);
        return toUserSummary(user, profile);
    }

    private AuthResponse issueTokens(User user, B2BProfile profile) {
        String accessToken = jwtService.generateAccessToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        return new AuthResponse(
                accessToken,
                refreshToken.getToken(),
                jwtService.getAccessTokenExpirationSeconds(),
                toUserSummary(user, profile)
        );
    }

    public UserSummaryResponse toUserSummary(User user, B2BProfile profile) {
        B2BProfileResponse profileResponse = profile == null ? null : new B2BProfileResponse(
                profile.getId(),
                profile.getCompanyName(),
                profile.getGstin(),
                profile.getBillingAddress(),
                profile.getStateCode(),
                profile.getKycStatus()
        );
        return new UserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getProvider(),
                user.isEnabled(),
                user.getCreatedAt(),
                profileResponse
        );
    }
}

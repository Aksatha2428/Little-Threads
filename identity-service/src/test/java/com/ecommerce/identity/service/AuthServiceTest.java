package com.ecommerce.identity.service;

import com.ecommerce.identity.dto.AuthResponse;
import com.ecommerce.identity.dto.LoginRequest;
import com.ecommerce.identity.dto.RegisterB2BRequest;
import com.ecommerce.identity.dto.RegisterRequest;
import com.ecommerce.identity.entity.AuthProvider;
import com.ecommerce.identity.entity.B2BProfile;
import com.ecommerce.identity.entity.KycStatus;
import com.ecommerce.identity.entity.RefreshToken;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.exception.ApiException;
import com.ecommerce.identity.repository.B2BProfileRepository;
import com.ecommerce.identity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private B2BProfileRepository b2bProfileRepository;
    @Mock
    private JwtService jwtService;
    @Mock
    private RefreshTokenService refreshTokenService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, b2bProfileRepository, passwordEncoder, jwtService, refreshTokenService);
    }

    @Test
    void registerB2C_savesUserAndReturnsTokens() {
        when(userRepository.existsByEmail("maya@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            u.setCreatedAt(Instant.now());
            return u;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("mock-access-token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);
        RefreshToken rt = new RefreshToken();
        rt.setToken("mock-refresh-token");
        when(refreshTokenService.createRefreshToken(any(User.class))).thenReturn(rt);

        AuthResponse response = authService.registerB2C(new RegisterRequest("Maya", "maya@example.com", "password123"));

        assertEquals("mock-access-token", response.accessToken());
        assertEquals("mock-refresh-token", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(Role.B2C, response.user().role());
        assertEquals(AuthProvider.LOCAL, response.user().provider());
    }

    @Test
    void registerB2B_savesPendingKycProfile() {
        when(userRepository.existsByEmail("buyer@kidsfashion.in")).thenReturn(false);
        when(b2bProfileRepository.existsByGstin("29ABCDE1234F1Z5")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            u.setCreatedAt(Instant.now());
            return u;
        });
        when(b2bProfileRepository.save(any(B2BProfile.class))).thenAnswer(inv -> {
            B2BProfile p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("b2b-access");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);
        RefreshToken rt = new RefreshToken();
        rt.setToken("b2b-refresh");
        when(refreshTokenService.createRefreshToken(any(User.class))).thenReturn(rt);

        AuthResponse response = authService.registerB2B(new RegisterB2BRequest(
                "Rohan",
                "buyer@kidsfashion.in",
                "password123",
                "Kids Fashion Pvt Ltd",
                "29ABCDE1234F1Z5",
                "12 MG Road, Bengaluru",
                "29"
        ));

        assertEquals(Role.B2B, response.user().role());
        assertNotNull(response.user().b2bProfile());
        assertEquals(KycStatus.PENDING, response.user().b2bProfile().kycStatus());
    }

    @Test
    void login_throwsUnauthorizedForWrongPassword() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("maya@example.com");
        user.setPasswordHash(passwordEncoder.encode("correct-password"));
        user.setProvider(AuthProvider.LOCAL);
        user.setEnabled(true);
        user.setRole(Role.B2C);

        when(userRepository.findByEmail("maya@example.com")).thenReturn(Optional.of(user));

        ApiException ex = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("maya@example.com", "wrong-password")));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }
}

package com.ecommerce.identity.controller;

import com.ecommerce.identity.dto.AuthResponse;
import com.ecommerce.identity.dto.LoginRequestDTO;
import com.ecommerce.identity.dto.RefreshTokenRequest;
import com.ecommerce.identity.dto.SignupRequestDTO;
import com.ecommerce.identity.dto.UserResponseDTO;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Register a new B2C customer account")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> registerB2C(
            @Valid @RequestBody SignupRequestDTO signupRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(signupRequestDTO, Role.B2C));
    }

    @Operation(summary = "Register a new B2B wholesale account")
    @PostMapping("/register/b2b")
    public ResponseEntity<AuthResponse> registerB2B(
            @Valid @RequestBody SignupRequestDTO signupRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(signupRequestDTO, Role.B2B));
    }

    @Operation(summary = "Generate access and refresh tokens on user login")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequestDTO loginRequestDTO) {

        Optional<AuthResponse> authOptional = authService.authenticate(loginRequestDTO);
        return authOptional
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @Operation(summary = "Exchange a valid refresh token for a new access + refresh token pair")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest refreshTokenRequest) {
        return ResponseEntity.ok(authService.refresh(refreshTokenRequest));
    }

    @Operation(summary = "Logout and revoke the current Bearer JWT and/or refresh token")
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody(required = false) RefreshTokenRequest refreshTokenRequest) {

        String accessToken = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7).trim()
                : null;
        String refreshToken = refreshTokenRequest != null ? refreshTokenRequest.refreshToken() : null;

        if ((accessToken == null || accessToken.isEmpty())
                && (refreshToken == null || refreshToken.isBlank())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        authService.logout(accessToken, refreshToken);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @Operation(summary = "Validate Token")
    @GetMapping("/validate")
    public ResponseEntity<Void> validateToken(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return authService.validateToken(authHeader.substring(7))
                ? ResponseEntity.ok().build()
                : ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @Operation(summary = "Get current authenticated user profile (any authenticated role)")
    @GetMapping("/me")
    public ResponseEntity<UserResponseDTO> me(Authentication authentication) {
        return ResponseEntity.ok(authService.getUserProfile(authentication.getName()));
    }

    @Operation(summary = "B2C-only endpoint")
    @PreAuthorize("hasRole('B2C')")
    @GetMapping("/b2c/profile")
    public ResponseEntity<Map<String, String>> b2cProfile(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "message", "Welcome B2C customer",
                "email", authentication.getName()
        ));
    }

    @Operation(summary = "B2B-only endpoint")
    @PreAuthorize("hasRole('B2B')")
    @GetMapping("/b2b/dashboard")
    public ResponseEntity<Map<String, String>> b2bDashboard(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "message", "Welcome B2B wholesale buyer",
                "email", authentication.getName()
        ));
    }

    @Operation(summary = "Admin-only endpoint: list all users")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/users")
    public ResponseEntity<List<UserResponseDTO>> listUsers() {
        return ResponseEntity.ok(authService.getAllUsers());
    }

    @Operation(summary = "Admin-only endpoint: create a new ADMIN account")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/register-admin")
    public ResponseEntity<AuthResponse> registerAdmin(
            @Valid @RequestBody SignupRequestDTO signupRequestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(signupRequestDTO, Role.ADMIN));
    }
}

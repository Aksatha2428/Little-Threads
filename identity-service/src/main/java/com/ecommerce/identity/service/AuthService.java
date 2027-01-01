package com.ecommerce.identity.service;

import com.ecommerce.identity.dto.LoginRequestDTO;
import com.ecommerce.identity.dto.LoginResponseDTO;
import com.ecommerce.identity.dto.SignupRequestDTO;
import com.ecommerce.identity.dto.UserResponseDTO;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil, TokenBlacklistService tokenBlacklistService) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    public Optional<String> authenticate(LoginRequestDTO loginRequestDTO) {
        String normalizedEmail = loginRequestDTO.getEmail().trim().toLowerCase();
        return userService.findByEmail(normalizedEmail)
                .filter(u -> u.getPassword() != null
                        && passwordEncoder.matches(loginRequestDTO.getPassword(), u.getPassword()))
                .map(u -> jwtUtil.generateToken(u.getEmail(), u.getRole()));
    }

    @Transactional
    public LoginResponseDTO register(SignupRequestDTO request, Role assignedRole) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userService.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(assignedRole);

        User saved = userService.save(user);
        String token = jwtUtil.generateToken(saved.getEmail(), saved.getRole());
        return new LoginResponseDTO(token);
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

    public void logout(String token) {
        var claims = jwtUtil.extractClaims(token);
        var exp = claims.getExpiration();
        tokenBlacklistService.revoke(token, exp != null ? exp.toInstant() : null);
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
}

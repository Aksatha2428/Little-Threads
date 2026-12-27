package com.ecommerce.identity;

import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.repository.UserRepository;
import com.ecommerce.identity.util.JwtUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:identity_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=bGl0dGxlLXRocmVhZHMtdGVzdC1zZWNyZXQta2V5LTIwMjYtMzJieXRlcyE="
})
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void registerB2C_and_login_and_validate_flow() throws Exception {
        // 1. Sign up B2C
        String signupBody = "{\"email\":\"buyer@littlethreads.com\",\"password\":\"Password@123\"}";
        MvcResult registerResult = mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String signupToken = extractToken(registerResult);
        assertEquals("buyer@littlethreads.com", jwtUtil.extractEmail(signupToken));
        assertEquals("B2C", jwtUtil.extractRole(signupToken));

        // 2. Duplicate sign-up returns 409 Conflict
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody))
                .andExpect(status().isConflict());

        // 3. Login with valid credentials
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String loginToken = extractToken(loginResult);

        // 4. Login with wrong password returns 401
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"buyer@littlethreads.com\",\"password\":\"WrongPass@1\"}"))
                .andExpect(status().isUnauthorized());

        // 5. Validate token endpoint
        mockMvc.perform(get("/validate")
                        .header("Authorization", "Bearer " + loginToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/validate"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rbac_enforces_B2C_B2B_and_ADMIN_access() throws Exception {
        // Register B2C user
        String b2cToken = extractToken(mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"b2c@littlethreads.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        // Register B2B user
        String b2bToken = extractToken(mockMvc.perform(post("/register/b2b")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"b2b@littlethreads.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        // Seed ADMIN user and login
        User admin = new User();
        admin.setEmail("admin@littlethreads.com");
        admin.setPassword(passwordEncoder.encode("AdminPass@123"));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        String adminToken = extractToken(mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@littlethreads.com\",\"password\":\"AdminPass@123\"}"))
                .andExpect(status().isOk())
                .andReturn());

        // Unauthenticated -> 401
        mockMvc.perform(get("/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin/users")).andExpect(status().isUnauthorized());

        // Authenticated /me -> 200 for any role
        mockMvc.perform(get("/me").header("Authorization", "Bearer " + b2cToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("B2C"));

        // B2C role checks
        mockMvc.perform(get("/b2c/profile").header("Authorization", "Bearer " + b2cToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/b2b/dashboard").header("Authorization", "Bearer " + b2cToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users").header("Authorization", "Bearer " + b2cToken))
                .andExpect(status().isForbidden());

        // B2B role checks
        mockMvc.perform(get("/b2b/dashboard").header("Authorization", "Bearer " + b2bToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/b2c/profile").header("Authorization", "Bearer " + b2bToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users").header("Authorization", "Bearer " + b2bToken))
                .andExpect(status().isForbidden());

        // ADMIN role checks
        mockMvc.perform(get("/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(post("/admin/register-admin")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin2@littlethreads.com\",\"password\":\"AdminPass@123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(get("/b2b/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void logout_revokesToken_and_blocksSubsequentRequests() throws Exception {
        String token = extractToken(mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"logout@littlethreads.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        // Token works before logout
        mockMvc.perform(get("/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/validate").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Logout revokes token
        mockMvc.perform(post("/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        // Revoked token is rejected on both /me and /validate
        mockMvc.perform(get("/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/validate").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    private String extractToken(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = node.get("token").asText();
        assertNotNull(token);
        assertFalse(token.isBlank());
        // Sanity check Base64 JWT structure
        assertEquals(3, token.split("\\.").length);
        assertNotNull(Base64.getUrlDecoder().decode(token.split("\\.")[0]));
        return token;
    }
}

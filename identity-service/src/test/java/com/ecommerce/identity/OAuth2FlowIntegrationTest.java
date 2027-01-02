package com.ecommerce.identity;

import com.ecommerce.identity.entity.AuthProvider;
import com.ecommerce.identity.entity.Role;
import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.repository.UserRepository;
import com.ecommerce.identity.security.OAuth2SuccessHandler;
import com.ecommerce.identity.service.CustomOAuth2UserService;
import com.ecommerce.identity.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "server.ssl.enabled=false",
        "app.jwt.private-key-path=file:../certs/private_key.pem",
        "app.jwt.public-key-path=file:../certs/public_key.pem",
        "spring.datasource.url=jdbc:h2:mem:identity_oauth_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=bGl0dGxlLXRocmVhZHMtdGVzdC1zZWNyZXQta2V5LTIwMjYtMzJieXRlcyE="
})
class OAuth2FlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CustomOAuth2UserService customOAuth2UserService;

    @Autowired
    private OAuth2SuccessHandler oAuth2SuccessHandler;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void oauth2_googleAndGithub_provisionsUser_and_issuesValidJwt() throws Exception {
        // 1. Simulate Google OAuth2 user provisioning
        OAuth2User googleUser = customOAuth2UserService.processOAuth2User("google", Map.of(
                "sub", "google-12345",
                "email", "oauth.google@littlethreads.com",
                "name", "Google Buyer"
        ));

        User savedGoogle = userRepository.findByEmail("oauth.google@littlethreads.com").orElseThrow();
        assertEquals(AuthProvider.GOOGLE, savedGoogle.getProvider());
        assertEquals("google-12345", savedGoogle.getProviderId());
        assertEquals(Role.B2C, savedGoogle.getRole());
        assertNull(savedGoogle.getPassword());

        // 2. Simulate OAuth2SuccessHandler minting JWT + redirecting to frontend callback
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        var auth = new UsernamePasswordAuthenticationToken(googleUser, null, googleUser.getAuthorities());

        oAuth2SuccessHandler.onAuthenticationSuccess(request, response, auth);
        String redirectedUrl = response.getRedirectedUrl();
        assertNotNull(redirectedUrl);
        assertTrue(redirectedUrl.contains("token="));

        String issuedJwt = redirectedUrl.substring(redirectedUrl.indexOf("token=") + 6);
        assertEquals("oauth.google@littlethreads.com", jwtUtil.extractEmail(issuedJwt));
        assertEquals("B2C", jwtUtil.extractRole(issuedJwt));

        // 3. Issued OAuth2 JWT works with existing /me and /b2c/profile authorization
        mockMvc.perform(get("/me").header("Authorization", "Bearer " + issuedJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("B2C"));
        mockMvc.perform(get("/b2c/profile").header("Authorization", "Bearer " + issuedJwt))
                .andExpect(status().isOk());

        // 4. Simulate GitHub OAuth2 user with private email (fallback to login@users.noreply.github.com)
        customOAuth2UserService.processOAuth2User("github", Map.of(
                "id", 987654,
                "login", "octokid"
        ));
        User savedGithub = userRepository.findByEmail("octokid@users.noreply.github.com").orElseThrow();
        assertEquals(AuthProvider.GITHUB, savedGithub.getProvider());
        assertEquals("987654", savedGithub.getProviderId());
    }
}

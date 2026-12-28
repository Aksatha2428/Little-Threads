package com.ecommerce.identity;

import com.ecommerce.identity.entity.User;
import com.ecommerce.identity.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.FileInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyStore;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "server.ssl.enabled=true",
        "server.ssl.certificate=file:../certs/tls-cert.pem",
        "server.ssl.certificate-private-key=file:../certs/tls-key.pem",
        "spring.datasource.url=jdbc:h2:mem:identity_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=bGl0dGxlLXRocmVhZHMtdGVzdC1zZWNyZXQta2V5LTIwMjYtMzJieXRlcyE="
})
class AuthControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        User user = new User();
        user.setEmail("buyer@littlethreads.com");
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setRole("B2C");
        userRepository.save(user);
    }

    @Test
    void login_and_validate_work_over_https_with_truststore() throws Exception {
        // 1. Login via MockMvc
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"buyer@littlethreads.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        JsonNode node = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = node.get("token").asText();

        // 2. Wrong password -> 401
        mockMvc.perform(post("/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"buyer@littlethreads.com\",\"password\":\"WrongPass@1\"}"))
                .andExpect(status().isUnauthorized());

        // 3. Real HTTPS call to /validate using certs/truststore.p12
        KeyStore trustStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream("../certs/truststore.p12")) {
            trustStore.load(fis, "changeit".toCharArray());
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trustStore);
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, tmf.getTrustManagers(), null);

        HttpClient httpsClient = HttpClient.newBuilder().sslContext(sslContext).build();
        HttpRequest validReq = HttpRequest.newBuilder()
                .uri(URI.create("https://localhost:" + port + "/validate"))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();

        HttpResponse<Void> validResp = httpsClient.send(validReq, HttpResponse.BodyHandlers.discarding());
        assertEquals(200, validResp.statusCode());

        // 4. Invalid token over HTTPS -> 401
        HttpRequest invalidReq = HttpRequest.newBuilder()
                .uri(URI.create("https://localhost:" + port + "/validate"))
                .header("Authorization", "Bearer invalid.jwt.token")
                .GET()
                .build();

        HttpResponse<Void> invalidResp = httpsClient.send(invalidReq, HttpResponse.BodyHandlers.discarding());
        assertEquals(401, invalidResp.statusCode());
    }
}

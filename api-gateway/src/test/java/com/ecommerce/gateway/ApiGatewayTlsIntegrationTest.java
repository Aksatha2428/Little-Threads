package com.ecommerce.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "server.ssl.enabled=true",
                "server.ssl.certificate=file:../certs/tls-cert.pem",
                "server.ssl.certificate-private-key=file:../certs/tls-key.pem",
                "app.ssl.trust-store=file:../certs/truststore.p12",
                "app.ssl.trust-store-password=changeit",
                "management.health.redis.enabled=false"
        }
)
class ApiGatewayTlsIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private WebClient.Builder webClientBuilder;

    @Test
    void webClientWithTruststore_connectsOverHttpsToGateway() {
        WebClient client = webClientBuilder.baseUrl("https://localhost:" + port).build();

        StepVerifier.create(client.get().uri("/actuator/health").retrieve().toBodilessEntity())
                .assertNext(response -> assertEquals(HttpStatus.OK, response.getStatusCode()))
                .verifyComplete();
    }
}

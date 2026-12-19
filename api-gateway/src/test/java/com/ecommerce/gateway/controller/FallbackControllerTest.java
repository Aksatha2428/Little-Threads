package com.ecommerce.gateway.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.*;

class FallbackControllerTest {

    private final FallbackController controller = new FallbackController();

    @Test
    void serviceFallback_returns503WithServiceDetails() {
        StepVerifier.create(controller.serviceFallback("orders"))
                .assertNext(response -> {
                    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
                    assertNotNull(response.getBody());
                    assertEquals(503, response.getBody().get("status"));
                    assertEquals("orders", response.getBody().get("service"));
                })
                .verifyComplete();
    }
}

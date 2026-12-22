package com.ecommerce.gateway.filter;

import com.ecommerce.gateway.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationFilterTest {

    private static final String SECRET = "little-threads-test-secret-key-at-least-32-bytes";
    private AuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new AuthenticationFilter(new JwtUtil(SECRET));
    }

    @Test
    void unauthenticatedExchange_passesThroughWithoutUserHeaders() {
        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/auth/login").build()
        );

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        StepVerifier.create(gatewayFilter.filter(exchange, chain)).verifyComplete();
        assertNotNull(forwarded.get());
        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void authenticatedJwt_propagatesUserIdAndRoleHeaders() {
        Jwt jwt = Jwt.withTokenValue("mock-rs256-token")
                .header("alg", "RS256")
                .subject("buyer@littlethreads.com")
                .claim("userId", "u-99")
                .claim("roles", List.of("B2B"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .build();

        JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt);

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders/123").build()
        );

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        Mono<Void> result = gatewayFilter.filter(exchange, chain)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));

        StepVerifier.create(result).verifyComplete();
        assertNotNull(forwarded.get());
        assertEquals("u-99", forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals("B2B", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }
}

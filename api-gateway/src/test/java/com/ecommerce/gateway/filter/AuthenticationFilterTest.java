package com.ecommerce.gateway.filter;

import com.ecommerce.gateway.util.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationFilterTest {

    private static final String SECRET = "little-threads-test-secret-key-at-least-32-bytes";
    private AuthenticationFilter filter;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        filter = new AuthenticationFilter(new JwtUtil(SECRET));
        signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void openEndpoint_bypassesAuthentication() {
        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login").build()
        );
        GatewayFilterChain chain = ex -> Mono.empty();

        StepVerifier.create(gatewayFilter.filter(exchange, chain)).verifyComplete();
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    void missingHeader_returnsUnauthorized() {
        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders/123").build()
        );
        GatewayFilterChain chain = ex -> Mono.empty();

        StepVerifier.create(gatewayFilter.filter(exchange, chain)).verifyComplete();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void validToken_propagatesUserIdAndRoleHeaders() {
        String token = Jwts.builder()
                .subject("u-99")
                .claim("userId", "u-99")
                .claim("role", "ADMIN")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey)
                .compact();

        GatewayFilter gatewayFilter = filter.apply(new AuthenticationFilter.Config());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/orders/123")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .build()
        );

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        StepVerifier.create(gatewayFilter.filter(exchange, chain)).verifyComplete();
        assertNotNull(forwarded.get());
        assertEquals("u-99", forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals("ADMIN", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }
}

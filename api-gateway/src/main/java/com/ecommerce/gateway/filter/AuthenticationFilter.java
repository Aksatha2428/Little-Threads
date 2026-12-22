package com.ecommerce.gateway.filter;

import com.ecommerce.gateway.util.JwtUtil;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Route-level gateway filter that forwards {@code X-User-Id} and {@code X-User-Role}
 * headers to downstream services from the RS256 {@link Jwt} already validated by
 * Spring Security's OAuth2 Resource Server ({@code SecurityConfig}).
 */
@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    public AuthenticationFilter(JwtUtil jwtUtil) {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(JwtAuthenticationToken.class::cast)
                .map(JwtAuthenticationToken::getToken)
                .map(jwt -> enrichHeaders(exchange.getRequest(), jwt))
                .defaultIfEmpty(exchange.getRequest())
                .flatMap(request -> chain.filter(exchange.mutate().request(request).build()));
    }

    private ServerHttpRequest enrichHeaders(ServerHttpRequest request, Jwt jwt) {
        ServerHttpRequest.Builder builder = request.mutate();
        String userId = jwt.getClaimAsString("userId");
        if (userId == null || userId.isBlank()) {
            userId = jwt.getSubject();
        }
        if (userId != null && !userId.isBlank()) {
            builder.header("X-User-Id", userId);
        }

        List<String> roles = jwt.getClaimAsStringList("roles");
        String role = (roles != null && !roles.isEmpty()) ? roles.get(0) : jwt.getClaimAsString("role");
        if (role != null && !role.isBlank()) {
            builder.header("X-User-Role", role);
        }
        return builder.build();
    }

    /**
     * Configuration placeholder for {@link AuthenticationFilter}.
     */
    public static class Config {
    }
}

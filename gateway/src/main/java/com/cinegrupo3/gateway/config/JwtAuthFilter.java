package com.cinegrupo3.gateway.config;

import java.security.Key;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {
    @Value("${security.jwt.secret-key}")
    private String secretKey;
    private static final Map<String, List<String>> PUBLIC_ROUTE_METHODS = Map.ofEntries(
            Map.entry("/api/v1/document-types", List.of("GET")),
            Map.entry("/api/v1/auth", List.of("GET", "POST")),
            Map.entry("/api/v1/swagger-ui", List.of("GET")),
            Map.entry("/api/v1/api-docs", List.of("GET")),
            Map.entry("/api/v1/v3/api-docs", List.of("GET")));

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod().name();
        if (isPublicRoute(path, method)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        System.out.println("AUTH HEADER: " + authHeader);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange);
        }

        String token = authHeader.substring(7);

        try {
            Claims claims = validateToken(token);

            System.out.println("TOKEN VALIDATED: " + claims.getSubject());

            ServerWebExchange mutated = exchange.mutate()
                    .request(r -> r.headers(headers -> {
                        headers.set("Authorization", "Bearer " + token);
                    }))
                    .build();

            return chain.filter(mutated);
        } catch (Exception e) {
            System.out.println("TOKEN VALIDATION FAILED: " + e.getMessage());
            return unauthorized(exchange);
        }

    }

    @Override
    public int getOrder() {
        return -1;
    }

    private Claims validateToken(String token) {

        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    private boolean isPublicRoute(String path, String method) {
        return PUBLIC_ROUTE_METHODS.entrySet().stream()
                .anyMatch(entry -> path.startsWith(entry.getKey()) &&
                        entry.getValue().contains(method));
    }
}

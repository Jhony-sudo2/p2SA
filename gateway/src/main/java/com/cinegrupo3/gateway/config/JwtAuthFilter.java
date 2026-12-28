package com.cinegrupo3.gateway.config;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {
    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthFilter.class);

    @Value("${security.jwt.secret-key}")
    private String secretKey;
    private static final Map<String, List<String>> PUBLIC_ROUTE_METHODS = Map.ofEntries(
            Map.entry("/api/v1/login", List.of("POST")),
            Map.entry("/api/v1/users", List.of("POST")),
            Map.entry("/api/files", List.of("GET")),
            Map.entry("/api/v1/elections/*/catalog", List.of("GET")),
            Map.entry("/api/v1/elections/*/participation", List.of("GET")),
            Map.entry("/api/v1/elections/*/results/preliminary", List.of("GET")),
            Map.entry("/api/v1/elections/*/results/final", List.of("GET")),
            Map.entry("/api/*/v3/api-docs", List.of("GET")));
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod().name();
        if (isPublicRoute(path, method)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorized(exchange);
        }

        String token = authHeader.substring(7);

        try {
            validateToken(token);

            ServerWebExchange mutated = exchange.mutate()
                    .request(r -> r.headers(headers -> {
                        headers.set("Authorization", "Bearer " + token);
                    }))
                    .build();

            return chain.filter(mutated);
        } catch (Exception e) {
            LOGGER.warn("Token rejected cause={}", e.getClass().getSimpleName());
            return unauthorized(exchange);
        }

    }

    @Override
    public int getOrder() {
        return -1;
    }

    private void validateToken(String token) {
        Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token);
    }

    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        String problem = "{\"type\":\"about:blank\",\"title\":\"Unauthorized\",\"status\":401,"
                + "\"detail\":\"A valid Bearer token is required\",\"instance\":\""
                + exchange.getRequest().getURI().getRawPath() + "\"}";
        DataBuffer body = response.bufferFactory().wrap(problem.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(body));
    }

    private boolean isPublicRoute(String path, String method) {
        return PUBLIC_ROUTE_METHODS.entrySet().stream()
                .anyMatch(entry -> PATH_MATCHER.match(entry.getKey(), path) &&
                        entry.getValue().contains(method));
    }
}

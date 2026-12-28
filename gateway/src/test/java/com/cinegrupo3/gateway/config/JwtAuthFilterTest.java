package com.cinegrupo3.gateway.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.Base64;

import javax.crypto.SecretKey;

import org.apache.http.HttpHeaders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

public class JwtAuthFilterTest {
    private JwtAuthFilter filter;
    private GatewayFilterChain chain;

    private final String secret = Base64.getEncoder().encodeToString(
            "mySuperSecretKeyForJwtTesting123456789012345".getBytes());

    @BeforeEach
    void setup() throws Exception {
        filter = new JwtAuthFilter();

        Field field = JwtAuthFilter.class.getDeclaredField("secretKey");
        field.setAccessible(true);
        field.set(filter, secret);

        chain = Mockito.mock(GatewayFilterChain.class);

        when(chain.filter(any()))
                .thenReturn(Mono.empty());
    }

    @Test
    void shouldAllowPublicRoute() {

        MockServerHttpRequest request = MockServerHttpRequest
                .post("/api/v1/login")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, times(1))
                .filter(any());
    }

    @Test
    void shouldReturn401WhenAuthorizationMissing() {

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/private/resource")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode());
        assertEquals(
                MediaType.APPLICATION_PROBLEM_JSON,
                exchange.getResponse().getHeaders().getContentType());
        assertEquals(
                "{\"type\":\"about:blank\",\"title\":\"Unauthorized\",\"status\":401,"
                        + "\"detail\":\"A valid Bearer token is required\","
                        + "\"instance\":\"/api/private/resource\"}",
                exchange.getResponse().getBodyAsString().block());

        verify(chain, never())
                .filter(any());
    }

    @Test
    void shouldReturn401WhenAuthorizationFormatInvalid() {

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/private/resource")
                .header(HttpHeaders.AUTHORIZATION, "InvalidToken")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode());

        verify(chain, never())
                .filter(any());
    }

    @Test
    void shouldAllowValidJwtToken() {

        SecretKey key = Keys.hmacShaKeyFor(
                Base64.getDecoder().decode(secret));

        String token = Jwts.builder()
                .setSubject("user123")
                .signWith(key)
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest
                .method(HttpMethod.GET, "/api/private/resource")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + token)
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, times(1))
                .filter(any());

        assertEquals(
                null,
                exchange.getResponse().getStatusCode());
    }

    @Test
    void shouldReturn401WhenJwtTokenInvalid() {

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/private/resource")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer invalid.jwt.token")
                .build();

        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exchange.getResponse().getStatusCode());

        verify(chain, never())
                .filter(any());
    }

    @Test
    void shouldReturnCorrectOrder() {
        assertEquals(-1, filter.getOrder());
    }
}

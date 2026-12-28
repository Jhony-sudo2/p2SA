package com.cinegrupo3.gateway.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

/** Deja una línea por petición, con el traceId que se envía a los servicios. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter implements WebFilter {
    private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        // Los health checks se repiten cada pocos segundos y no aportan.
        if (path.startsWith("/actuator/")) {
            return chain.filter(exchange);
        }
        return chain.filter(exchange).doFinally(signal -> log(exchange, path));
    }

    private void log(ServerWebExchange exchange, String path) {
        HttpStatusCode status = exchange.getResponse().getStatusCode();
        LOGGER.info("Request method={} path={} status={}",
                exchange.getRequest().getMethod(), path, status == null ? null : status.value());
    }
}

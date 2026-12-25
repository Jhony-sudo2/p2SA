package com.cinegrupo3.gateway.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.web.cors.reactive.CorsWebFilter;

public class CorsConfigTest {
    @Test
    void shouldCreateCorsFilterBean() {

        CorsConfig config = new CorsConfig();

        CorsWebFilter filter = config.corsWebFilter();

        assertNotNull(filter);
    }
}

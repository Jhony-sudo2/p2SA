package com.sa.empadronamiento.shared.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Deja una línea por petición, para seguir un traceId entre servicios. Va después del filtro que abre
 * la traza y antes de la seguridad, así también registra los 401 y 403. No registra parámetros,
 * encabezados ni cuerpos.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class RequestLoggingFilter extends OncePerRequestFilter {
  private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    boolean completed = false;
    try {
      filterChain.doFilter(request, response);
      completed = true;
    } finally {
      int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
      LOGGER.info("Request method={} path={} status={}",
          request.getMethod(), request.getRequestURI(), status);
    }
  }

  /** Los health checks se repiten cada pocos segundos y no aportan. */
  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return request.getRequestURI().contains("/actuator/");
  }
}

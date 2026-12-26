package com.sa.elecciones.shared.configs;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Los endpoints internos solo aceptan tokens de servicio. Se ejecuta tras HeaderAuthInterceptor. */
@Component
public class InternalAccessInterceptor implements HandlerInterceptor {
  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    if (!"SERVICE".equals(request.getAttribute("authType"))) {
      throw new AccessDeniedException("A service token is required");
    }
    return true;
  }
}

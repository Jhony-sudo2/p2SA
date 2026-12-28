package com.sa.empadronamiento.infrastructure.errors;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * common-security responde los 401 y 403 con su propio formato; aquí se cambian a Problem Details. Va
 * antes de la seguridad y retiene la respuesta hasta el final para poder reemplazar su cuerpo.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 3)
public class SecurityProblemFilter extends OncePerRequestFilter {
  private final JsonMapper jsonMapper;

  public SecurityProblemFilter(JsonMapper jsonMapper) {
    this.jsonMapper = jsonMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    BufferedResponse buffered = new BufferedResponse(response);
    filterChain.doFilter(request, buffered);
    if (buffered.getStatus() == HttpServletResponse.SC_UNAUTHORIZED) {
      buffered.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
      writeProblem(request, buffered, HttpStatus.UNAUTHORIZED, "A valid Bearer token is required");
    } else if (buffered.getStatus() == HttpServletResponse.SC_FORBIDDEN) {
      writeProblem(request, buffered, HttpStatus.FORBIDDEN, "Access denied");
    }
    buffered.copyBodyToResponse();
  }

  private void writeProblem(
      HttpServletRequest request, BufferedResponse response, HttpStatus status, String detail)
      throws IOException {
    if (isProblemDetail(response)) {
      return;
    }
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(status.getReasonPhrase());
    problem.setInstance(URI.create(request.getRequestURI()));
    response.resetBuffer();
    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
    response.getOutputStream().write(jsonMapper.writeValueAsBytes(problem));
  }

  private boolean isProblemDetail(HttpServletResponse response) {
    String contentType = response.getContentType();
    return contentType != null && contentType.startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
  }

  /** Spring Security rechaza las rutas desconocidas con sendError, que enviaría la respuesta ya mismo. */
  private static class BufferedResponse extends ContentCachingResponseWrapper {
    BufferedResponse(HttpServletResponse response) {
      super(response);
    }

    @Override
    public void sendError(int status, String message) throws IOException {
      if (status == SC_UNAUTHORIZED || status == SC_FORBIDDEN) {
        setStatus(status);
        return;
      }
      super.sendError(status, message);
    }
  }
}

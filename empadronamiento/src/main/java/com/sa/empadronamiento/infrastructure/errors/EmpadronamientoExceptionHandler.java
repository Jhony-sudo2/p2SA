package com.sa.empadronamiento.infrastructure.errors;

import com.sa.empadronamiento.application.exception.EmpadronamientoNotFoundException;
import com.sa.empadronamiento.application.exception.RegistrationInProgressException;
import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import com.sa.empadronamiento.domain.SagaNotActiveException;
import com.transportes.common_security.exceptions.InvalidUserException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class EmpadronamientoExceptionHandler {
  @ExceptionHandler(EmpadronamientoNotFoundException.class)
  public ResponseEntity<ProblemDetail> notFound(
      EmpadronamientoNotFoundException exception, HttpServletRequest request) {
    return respond(HttpStatus.NOT_FOUND, exception.getMessage(), request);
  }

  @ExceptionHandler(RegistrationInProgressException.class)
  public ResponseEntity<ProblemDetail> inProgress(
      RegistrationInProgressException exception, HttpServletRequest request) {
    return respond(HttpStatus.CONFLICT, exception.getMessage(), request);
  }

  @ExceptionHandler({ServiceUnavailableException.class, SagaNotActiveException.class})
  public ResponseEntity<ProblemDetail> unavailable(
      RuntimeException exception, HttpServletRequest request) {
    return respond(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), request);
  }

  /** Un token de servicio en un endpoint de usuario: la credencial es válida, pero no tiene permiso. */
  @ExceptionHandler(InvalidUserException.class)
  public ResponseEntity<ProblemDetail> notAUser(
      InvalidUserException exception, HttpServletRequest request) {
    return respond(HttpStatus.FORBIDDEN, exception.getMessage(), request);
  }

  private ResponseEntity<ProblemDetail> respond(
      HttpStatus status, String detail, HttpServletRequest request) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(status.getReasonPhrase());
    problem.setInstance(URI.create(request.getRequestURI()));
    return ResponseEntity.status(status).body(problem);
  }
}

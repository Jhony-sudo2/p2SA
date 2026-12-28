package com.sa.votacion.infrastructure.errors;

import com.sa.votacion.application.exception.ServiceUnavailableException;
import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesForbiddenException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.domain.BallotRejectedException;
import com.sa.votacion.domain.ElectionRuleException;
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
public class VotacionesExceptionHandler {
  @ExceptionHandler(VotacionesNotFoundException.class)
  public ResponseEntity<ProblemDetail> notFound(
      VotacionesNotFoundException exception, HttpServletRequest request) {
    return respond(HttpStatus.NOT_FOUND, exception.getMessage(), request);
  }

  @ExceptionHandler(VotacionesForbiddenException.class)
  public ResponseEntity<ProblemDetail> forbidden(
      VotacionesForbiddenException exception, HttpServletRequest request) {
    return respond(HttpStatus.FORBIDDEN, exception.getMessage(), request);
  }

  @ExceptionHandler(VotacionesConflictException.class)
  public ResponseEntity<ProblemDetail> conflict(
      VotacionesConflictException exception, HttpServletRequest request) {
    return respond(HttpStatus.CONFLICT, exception.getMessage(), request);
  }

  @ExceptionHandler(BallotRejectedException.class)
  public ResponseEntity<ProblemDetail> ballotRejected(
      BallotRejectedException exception, HttpServletRequest request) {
    return respond(HttpStatus.CONFLICT, exception.getMessage(), request);
  }

  @ExceptionHandler(ElectionRuleException.class)
  public ResponseEntity<ProblemDetail> electionRule(
      ElectionRuleException exception, HttpServletRequest request) {
    return respond(HttpStatus.CONFLICT, exception.getMessage(), request);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ProblemDetail> badRequest(
      IllegalArgumentException exception, HttpServletRequest request) {
    return respond(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
  }

  @ExceptionHandler(ServiceUnavailableException.class)
  public ResponseEntity<ProblemDetail> unavailable(
      ServiceUnavailableException exception, HttpServletRequest request) {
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

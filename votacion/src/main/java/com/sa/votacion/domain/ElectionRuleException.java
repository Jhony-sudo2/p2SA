package com.sa.votacion.domain;

/** Una regla de la elección no permite la operación en el estado o la fecha actuales. */
public class ElectionRuleException extends RuntimeException {
  public ElectionRuleException(String message) {
    super(message);
  }
}

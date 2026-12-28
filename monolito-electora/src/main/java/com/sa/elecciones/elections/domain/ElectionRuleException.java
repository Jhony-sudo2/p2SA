package com.sa.elecciones.elections.domain;

/** Una regla del negocio no permite la operación en el estado o la fecha actuales. */
public class ElectionRuleException extends RuntimeException {
  public ElectionRuleException(String message) {
    super(message);
  }
}

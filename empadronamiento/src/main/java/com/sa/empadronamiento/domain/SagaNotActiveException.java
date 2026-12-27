package com.sa.empadronamiento.domain;

/** La SAGA ya terminó o se está compensando, así que no puede seguir avanzando. */
public class SagaNotActiveException extends RuntimeException {
  public SagaNotActiveException() {
    super("La solicitud de empadronamiento ya no está en curso. Inténtelo de nuevo.");
  }
}

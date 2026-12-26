package com.sa.empadronamiento.application.exception;

/** Otro servicio no respondió o falló; la operación no se completó. */
public class ServiceUnavailableException extends RuntimeException {
  public ServiceUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}

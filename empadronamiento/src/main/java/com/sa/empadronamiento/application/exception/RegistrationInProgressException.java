package com.sa.empadronamiento.application.exception;

public class RegistrationInProgressException extends RuntimeException {
  public RegistrationInProgressException() {
    super("Ya hay una solicitud de empadronamiento en curso para esta elección.");
  }
}

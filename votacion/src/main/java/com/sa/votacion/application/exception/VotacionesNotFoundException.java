package com.sa.votacion.application.exception;

public class VotacionesNotFoundException extends RuntimeException {
  public VotacionesNotFoundException(String message) {
    super(message);
  }
}

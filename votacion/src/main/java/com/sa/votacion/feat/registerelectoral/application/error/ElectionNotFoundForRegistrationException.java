package com.sa.votacion.feat.registerelectoral.application.error;

public class ElectionNotFoundForRegistrationException extends RuntimeException {
  public ElectionNotFoundForRegistrationException(Long electionId) {
    super("No se encontró la elección con ID: " + electionId);
  }
}

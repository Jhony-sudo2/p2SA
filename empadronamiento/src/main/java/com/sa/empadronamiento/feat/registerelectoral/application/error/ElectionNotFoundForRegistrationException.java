package com.sa.empadronamiento.feat.registerelectoral.application.error;

public class ElectionNotFoundForRegistrationException extends RegistrationRejectedException {
  public ElectionNotFoundForRegistrationException(Long electionId) {
    super("No se encontró la elección con ID: " + electionId);
  }
}

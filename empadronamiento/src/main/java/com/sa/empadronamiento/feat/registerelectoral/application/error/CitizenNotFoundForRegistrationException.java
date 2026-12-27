package com.sa.empadronamiento.feat.registerelectoral.application.error;

public class CitizenNotFoundForRegistrationException extends RegistrationRejectedException {
  public CitizenNotFoundForRegistrationException(Long userId) {
    super("RENAP no encontró los datos del ciudadano asociado al usuario con ID: " + userId);
  }
}

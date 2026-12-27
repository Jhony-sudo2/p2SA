package com.sa.empadronamiento.feat.registerelectoral.application.error;

public class TablesNotFoundException extends RegistrationRejectedException {
  public TablesNotFoundException(Long electionId, String municipalityCode) {
    super(String.format(
        "No hay cupo para la elección con ID %d en el municipio %s, o la elección ya no "
            + "acepta empadronamientos.",
        electionId,
        municipalityCode));
  }
}

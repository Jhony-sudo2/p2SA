package com.sa.empadronamiento.feat.consultpadron.web;

import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.feat.consultpadron.application.RegisteredVotersData;

public final class Mapper {
  private Mapper() {}

  public static PadronRegistrationResponse toResponse(RegisterElectoralData registration) {
    return new PadronRegistrationResponse(
        registration.id(), registration.electionId(), registration.userId(),
        registration.electoralTableId(), registration.departmentCode(),
        registration.municipalityCode(), registration.enabledAtRegistration(),
        registration.registeredAt());
  }

  public static RegisteredVotersResponse toResponse(RegisteredVotersData voters) {
    return new RegisteredVotersResponse(
        voters.departmentCode(), voters.municipalityCode(), voters.registeredVoters());
  }
}

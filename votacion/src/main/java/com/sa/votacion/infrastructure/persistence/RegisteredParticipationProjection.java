package com.sa.votacion.infrastructure.persistence;

public interface RegisteredParticipationProjection {
  String getDepartmentCode();

  String getMunicipalityCode();

  Long getRegisteredVoters();

  Long getParticipants();
}

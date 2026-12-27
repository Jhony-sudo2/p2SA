package com.sa.empadronamiento.infrastructure.persistence;

public interface RegisteredVotersProjection {
  String getDepartmentCode();

  String getMunicipalityCode();

  Long getRegisteredVoters();
}

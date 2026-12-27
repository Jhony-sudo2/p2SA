package com.sa.votacion.infrastructure.persistence;

public interface MunicipalityBallotsProjection {
  String getMunicipalityCode();

  Long getBallots();
}

package com.sa.votacion.infrastructure.persistence;

public interface BallotSelectionTallyProjection {
  String getMunicipalityCode();

  String getPublicOffice();

  Long getCandidacyId();

  Boolean getBlank();

  Long getVoteCount();
}

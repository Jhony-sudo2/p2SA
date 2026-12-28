package com.sa.votacion.domain;

public record BallotSelection(PublicOffice publicOffice, Long candidacyId, boolean blank) {
  public BallotSelection {
    if (publicOffice == null) {
      throw new IllegalArgumentException("Every selection requires a public office and blank flag");
    }
    if (blank && candidacyId != null) {
      throw new IllegalArgumentException("A blank vote cannot include a candidacy");
    }
    if (!blank && candidacyId == null) {
      throw new IllegalArgumentException("A candidacy is required for a non-blank vote");
    }
  }
}

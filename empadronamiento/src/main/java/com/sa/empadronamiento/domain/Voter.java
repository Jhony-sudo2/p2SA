package com.sa.empadronamiento.domain;

import java.time.LocalDate;

public record Voter(boolean enabledInRenap, LocalDate birthDate) {
  private static final int MINIMUM_AGE = 18;

  /** Sin fecha de nacimiento no se puede comprobar la edad. */
  public boolean isEnabled() {
    return enabledInRenap && birthDate != null;
  }

  /** Quien cumple los 18 el mismo día de la elección sí puede empadronarse. */
  public boolean isOfLegalAgeOn(LocalDate electionDay) {
    LocalDate legalAgeDay = birthDate.plusYears(MINIMUM_AGE);
    return !legalAgeDay.isAfter(electionDay);
  }
}

package com.sa.empadronamiento.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** La elección vista desde el empadronamiento: decide hasta cuándo se puede empadronar. */
@Getter
@AllArgsConstructor
public class Election {
  public static final ZoneId ZONA = ZoneId.of("America/Guatemala");

  private final Long id;
  private final OffsetDateTime voterRegistrationDeadline;
  private final OffsetDateTime startDate;
  private final ElectionState state;

  /** El límite se compara por día: el día del límite todavía se acepta. */
  public boolean isRegistrationOpen(LocalDate registrationDate) {
    LocalDate lastDay = voterRegistrationDeadline.atZoneSameInstant(ZONA).toLocalDate();
    return state == ElectionState.PROGRAMADA && !registrationDate.isAfter(lastDay);
  }

  public LocalDate getElectionDay() {
    return startDate.atZoneSameInstant(ZONA).toLocalDate();
  }
}

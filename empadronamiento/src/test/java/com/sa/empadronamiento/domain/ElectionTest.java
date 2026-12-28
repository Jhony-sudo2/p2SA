package com.sa.empadronamiento.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ElectionTest {
  private static final LocalDate LAST_DAY = LocalDate.of(2027, 5, 15);

  @Test
  void acceptsRegistrationsThroughTheLastDay() {
    Election election = election(ElectionState.PROGRAMADA);

    assertTrue(election.isRegistrationOpen(LAST_DAY.minusDays(1)));
    assertTrue(election.isRegistrationOpen(LAST_DAY));
    assertFalse(election.isRegistrationOpen(LAST_DAY.plusDays(1)));
  }

  @ParameterizedTest
  @EnumSource(value = ElectionState.class, mode = EnumSource.Mode.EXCLUDE, names = "PROGRAMADA")
  void rejectsRegistrationsInAnyOtherState(ElectionState state) {
    assertFalse(election(state).isRegistrationOpen(LAST_DAY.minusDays(1)));
  }

  /** 23:59 y 22:00 en Guatemala ya son el día siguiente en UTC. */
  @Test
  void daysAreCountedInGuatemala() {
    Election election = new Election(1L, OffsetDateTime.parse("2027-05-16T05:59:00Z"),
        OffsetDateTime.parse("2027-06-02T04:00:00Z"), ElectionState.PROGRAMADA);

    assertFalse(election.isRegistrationOpen(LAST_DAY.plusDays(1)));
    assertEquals(LocalDate.of(2027, 6, 1), election.getElectionDay());
  }

  private static Election election(ElectionState state) {
    return new Election(1L, OffsetDateTime.parse("2027-05-15T23:59:00-06:00"),
        OffsetDateTime.parse("2027-06-01T06:00:00-06:00"), state);
  }
}

package com.sa.elecciones.elections.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ElectionTest {
  private static final OffsetDateTime CREATED = OffsetDateTime.parse("2027-01-01T08:00:00-06:00");
  private static final OffsetDateTime PARTIES = OffsetDateTime.parse("2027-02-01T08:00:00-06:00");
  private static final OffsetDateTime CANDIDACIES = OffsetDateTime.parse("2027-03-01T08:00:00-06:00");
  private static final OffsetDateTime VOTERS = OffsetDateTime.parse("2027-05-01T08:00:00-06:00");
  private static final OffsetDateTime START = OffsetDateTime.parse("2027-06-06T06:00:00-06:00");
  private static final OffsetDateTime END = OffsetDateTime.parse("2027-06-06T18:00:00-06:00");
  private static final SchedulingRequirements READY =
      new SchedulingRequirements(true, true, true, List.of());

  private final Election election =
      Election.create(" E-1 ", " Elecciones ", PARTIES, CANDIDACIES, VOTERS, START, END, CREATED);

  @Test
  void isCreatedInConfiguration() {
    assertEquals(ElectionState.CONFIGURACION, election.getState());
    assertEquals("E-1", election.getCode());
  }

  @Test
  void goesThroughEveryStateInOrder() {
    election.schedule(READY, CANDIDACIES);
    assertEquals(ElectionState.PROGRAMADA, election.getState());
    election.open(START);
    assertEquals(ElectionState.ABIERTA, election.getState());
    election.close(END);
    assertEquals(ElectionState.CERRADA, election.getState());
    election.publish(END.plusHours(1));
    assertEquals(ElectionState.PUBLICADA, election.getState());
    assertEquals(END.plusHours(1), election.getUpdatedAt());
  }

  @Test
  void cannotSkipStates() {
    assertThrows(ElectionRuleException.class, () -> election.open(START));
    assertThrows(ElectionRuleException.class, () -> election.close(END));
    assertThrows(ElectionRuleException.class, () -> election.publish(END));
    assertEquals(ElectionState.CONFIGURACION, election.getState());
  }

  @Test
  void registrationIsOpenOnlyBeforeItsDeadline() {
    assertDoesNotThrow(() -> election.requirePartyRegistrationOpen(PARTIES.minusSeconds(1)));
    assertThrows(ElectionRuleException.class, () -> election.requirePartyRegistrationOpen(PARTIES));
    assertDoesNotThrow(() -> election.requireCandidacyRegistrationOpen(CANDIDACIES.minusSeconds(1)));
    assertThrows(ElectionRuleException.class,
        () -> election.requireCandidacyRegistrationOpen(CANDIDACIES));
    assertThrows(IllegalArgumentException.class, () -> election.requirePartyRegistrationOpen(null));
  }

  @Test
  void registrationIsClosedOutsideConfiguration() {
    election.schedule(READY, CANDIDACIES);

    assertThrows(ElectionRuleException.class,
        () -> election.requirePartyRegistrationOpen(PARTIES.minusSeconds(1)));
    assertThrows(ElectionRuleException.class,
        () -> election.requireCandidacyRegistrationOpen(CANDIDACIES.minusSeconds(1)));
  }

  @Test
  void candidatesMustBeEighteenOnElectionDay() {
    LocalDate eighteenThatDay = START.toLocalDate().minusYears(18);

    assertDoesNotThrow(() -> election.requireCandidateOfLegalAge(eighteenThatDay));
    assertThrows(ElectionRuleException.class,
        () -> election.requireCandidateOfLegalAge(eighteenThatDay.plusDays(1)));
  }

  @Test
  void cannotBeScheduledBeforeTheCandidacyDeadline() {
    assertThrows(ElectionRuleException.class,
        () -> election.schedule(READY, CANDIDACIES.minusSeconds(1)));
  }

  @Test
  void cannotBeScheduledWithoutItsRequirements() {
    assertCannotSchedule(new SchedulingRequirements(false, true, true, List.of()));
    assertCannotSchedule(new SchedulingRequirements(true, false, true, List.of()));
    assertCannotSchedule(new SchedulingRequirements(true, true, false, List.of()));
    assertCannotSchedule(new SchedulingRequirements(true, true, true, List.of("0905")));
  }

  @Test
  void opensOnlyDuringTheElectionDay() {
    election.schedule(READY, CANDIDACIES);

    assertThrows(ElectionRuleException.class, () -> election.open(START.minusSeconds(1)));
    assertThrows(ElectionRuleException.class, () -> election.open(END));
  }

  @Test
  void cannotCloseBeforeItsEnd() {
    election.schedule(READY, CANDIDACIES);
    election.open(START);

    assertThrows(ElectionRuleException.class, () -> election.close(END.minusSeconds(1)));
  }

  @Test
  void theCalendarIsFrozenOnceScheduled() {
    election.schedule(READY, CANDIDACIES);

    assertThrows(ElectionRuleException.class,
        () -> election.changeCalendar(PARTIES, CANDIDACIES, VOTERS, START, END, CREATED));
  }

  @Test
  void rejectsACalendarOutOfOrder() {
    assertThrows(IllegalArgumentException.class,
        () -> election.changeCalendar(PARTIES, CANDIDACIES, VOTERS, END, START, CREATED));
    assertEquals(START, election.getStartDate());
  }

  private void assertCannotSchedule(SchedulingRequirements requirements) {
    assertThrows(ElectionRuleException.class, () -> election.schedule(requirements, CANDIDACIES));
    assertEquals(ElectionState.CONFIGURACION, election.getState());
  }
}

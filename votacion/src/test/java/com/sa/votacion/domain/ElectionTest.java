package com.sa.votacion.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ElectionTest {
  private static final OffsetDateTime START = OffsetDateTime.parse("2027-06-01T06:00:00-06:00");
  private static final OffsetDateTime END = OffsetDateTime.parse("2027-06-01T18:00:00-06:00");

  @Test
  void acceptsVotesFromTheStartUntilJustBeforeTheEnd() {
    Election election = election(ElectionState.ABIERTA);

    assertDoesNotThrow(() -> election.requireVotingOpen(START));
    assertDoesNotThrow(() -> election.requireVotingOpen(END.minusSeconds(1)));
  }

  @Test
  void rejectsVotesBeforeTheStart() {
    Election election = election(ElectionState.ABIERTA);

    assertThrows(ElectionRuleException.class, () -> election.requireVotingOpen(START.minusSeconds(1)));
  }

  @Test
  void rejectsVotesFromTheEndOnwards() {
    Election election = election(ElectionState.ABIERTA);

    assertThrows(ElectionRuleException.class, () -> election.requireVotingOpen(END));
  }

  @ParameterizedTest
  @EnumSource(value = ElectionState.class, mode = EnumSource.Mode.EXCLUDE, names = "ABIERTA")
  void rejectsVotesInAnyOtherStateEvenWithinTheSchedule(ElectionState state) {
    Election election = election(state);

    assertThrows(ElectionRuleException.class, () -> election.requireVotingOpen(START.plusHours(1)));
  }

  @Test
  void resultsArePublishedFromTheEndOfAClosedElection() {
    Election election = election(ElectionState.CERRADA);

    assertDoesNotThrow(() -> election.requirePreliminaryPublicationAllowed(END));
    assertDoesNotThrow(() -> election.requireFinalPublicationAllowed(END));
    assertThrows(ElectionRuleException.class,
        () -> election.requirePreliminaryPublicationAllowed(END.minusSeconds(1)));
    assertThrows(ElectionRuleException.class,
        () -> election.requireFinalPublicationAllowed(END.minusSeconds(1)));
  }

  @ParameterizedTest
  @EnumSource(value = ElectionState.class, mode = EnumSource.Mode.EXCLUDE, names = "CERRADA")
  void resultsAreNotPublishedInAnyOtherState(ElectionState state) {
    Election election = election(state);

    assertThrows(ElectionRuleException.class, () -> election.requirePreliminaryPublicationAllowed(END));
    assertThrows(ElectionRuleException.class, () -> election.requireFinalPublicationAllowed(END));
  }

  private static Election election(ElectionState state) {
    return new Election(1L, START, END, state);
  }
}

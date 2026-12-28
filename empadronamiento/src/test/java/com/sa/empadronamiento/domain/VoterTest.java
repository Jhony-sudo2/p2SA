package com.sa.empadronamiento.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class VoterTest {
  private static final LocalDate ELECTION_DAY = LocalDate.of(2027, 6, 1);

  @Test
  void acceptsWhoTurnsEighteenOnElectionDay() {
    assertTrue(new Voter(true, LocalDate.of(2009, 6, 1)).isOfLegalAgeOn(ELECTION_DAY));
    assertFalse(new Voter(true, LocalDate.of(2009, 6, 2)).isOfLegalAgeOn(ELECTION_DAY));
  }

  @Test
  void isEnabledOnlyIfRenapSaysSoAndTheBirthDateIsKnown() {
    LocalDate birthDate = LocalDate.of(1990, 1, 1);

    assertTrue(new Voter(true, birthDate).isEnabled());
    assertFalse(new Voter(false, birthDate).isEnabled());
    assertFalse(new Voter(true, null).isEnabled());
  }
}

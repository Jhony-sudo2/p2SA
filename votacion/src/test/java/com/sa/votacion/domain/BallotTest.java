package com.sa.votacion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class BallotTest {
  private static final Long ELECTION_ID = 1L;
  private static final String MUNICIPALITY = "0905";
  private static final BallotSelection PRESIDENT =
      new BallotSelection(PublicOffice.PRESIDENCIA, 10L, false);
  private static final BallotSelection MAYOR =
      new BallotSelection(PublicOffice.ALCALDIA, 20L, false);
  private static final List<BallotCandidacy> CANDIDACIES = List.of(
      new BallotCandidacy(10L, PublicOffice.PRESIDENCIA, null),
      new BallotCandidacy(20L, PublicOffice.ALCALDIA, MUNICIPALITY),
      new BallotCandidacy(30L, PublicOffice.ALCALDIA, "0914"));

  @Test
  void acceptsOneSelectionPerOffice() {
    Ballot ballot = cast(PRESIDENT, MAYOR);

    assertEquals(List.of(PRESIDENT, MAYOR), ballot.getSelections());
  }

  @Test
  void acceptsBlankVotesInBothOffices() {
    Ballot ballot = cast(blank(PublicOffice.PRESIDENCIA), blank(PublicOffice.ALCALDIA));

    assertEquals(2, ballot.getSelections().size());
  }

  @Test
  void rejectsAnIncompleteBallot() {
    assertThrows(IllegalArgumentException.class, () -> cast(PRESIDENT));
  }

  @Test
  void rejectsTwoSelectionsForTheSameOffice() {
    assertThrows(IllegalArgumentException.class,
        () -> cast(PRESIDENT, blank(PublicOffice.PRESIDENCIA)));
  }

  @Test
  void rejectsACandidacyThatIsNotApproved() {
    BallotSelection unknown = new BallotSelection(PublicOffice.ALCALDIA, 99L, false);

    assertThrows(BallotRejectedException.class, () -> cast(PRESIDENT, unknown));
  }

  @Test
  void rejectsACandidacyFromAnotherOffice() {
    BallotSelection presidentAsMayor = new BallotSelection(PublicOffice.ALCALDIA, 10L, false);

    assertThrows(BallotRejectedException.class, () -> cast(PRESIDENT, presidentAsMayor));
  }

  @Test
  void rejectsAMayorFromAnotherMunicipality() {
    BallotSelection otherMayor = new BallotSelection(PublicOffice.ALCALDIA, 30L, false);

    assertThrows(BallotRejectedException.class, () -> cast(PRESIDENT, otherMayor));
  }

  @Test
  void aSelectionIsEitherACandidacyOrBlank() {
    assertThrows(IllegalArgumentException.class,
        () -> new BallotSelection(PublicOffice.ALCALDIA, 20L, true));
    assertThrows(IllegalArgumentException.class,
        () -> new BallotSelection(PublicOffice.ALCALDIA, null, false));
  }

  private static Ballot cast(BallotSelection... selections) {
    return Ballot.cast(ELECTION_ID, MUNICIPALITY, List.of(selections), CANDIDACIES);
  }

  private static BallotSelection blank(PublicOffice office) {
    return new BallotSelection(office, null, true);
  }
}

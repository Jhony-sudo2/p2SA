package com.sa.votacion.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Ballot {
  private final Long electionId;
  private final String municipalityCode;
  private final List<BallotSelection> selections;

  public static Ballot cast(
      Long electionId,
      String municipalityCode,
      List<BallotSelection> selections,
      List<BallotCandidacy> approvedCandidacies) {
    validateOneSelectionPerOffice(selections);
    for (BallotSelection selection : selections) {
      if (!selection.blank()) {
        validateCandidacy(selection, municipalityCode, approvedCandidacies);
      }
    }
    return new Ballot(electionId, municipalityCode, List.copyOf(selections));
  }

  private static void validateOneSelectionPerOffice(List<BallotSelection> selections) {
    if (selections.size() != PublicOffice.values().length) {
      throw new IllegalArgumentException("Exactly one selection for each public office is required");
    }
    Set<PublicOffice> selectedOffices = new HashSet<>();
    for (BallotSelection selection : selections) {
      if (!selectedOffices.add(selection.publicOffice())) {
        throw new IllegalArgumentException("Only one selection per public office is allowed");
      }
    }
  }

  private static void validateCandidacy(
      BallotSelection selection, String municipalityCode, List<BallotCandidacy> approvedCandidacies) {
    BallotCandidacy candidacy = findCandidacy(selection.candidacyId(), approvedCandidacies);
    if (candidacy.publicOffice() != selection.publicOffice()) {
      throw new BallotRejectedException("Selected candidacy belongs to another public office");
    }
    if (candidacy.publicOffice() == PublicOffice.ALCALDIA
        && !municipalityCode.equals(candidacy.municipalityCode())) {
      throw new BallotRejectedException(
          "Selected mayoral candidacy is outside the voter's municipality");
    }
  }

  private static BallotCandidacy findCandidacy(
      Long candidacyId, List<BallotCandidacy> approvedCandidacies) {
    for (BallotCandidacy candidacy : approvedCandidacies) {
      if (candidacy.id().equals(candidacyId)) {
        return candidacy;
      }
    }
    throw new BallotRejectedException("Selected candidacy is not approved for this election");
  }
}

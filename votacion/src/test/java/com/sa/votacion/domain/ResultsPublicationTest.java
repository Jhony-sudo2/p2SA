package com.sa.votacion.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ResultsPublicationTest {
  private static final ResultsPublication WITHOUT_RESULTS = new ResultsPublication(0, 0, 0);
  private static final ResultsPublication UNPUBLISHED = new ResultsPublication(4, 0, 0);
  private static final ResultsPublication PRELIMINARY = new ResultsPublication(0, 4, 0);
  private static final ResultsPublication DEFINITIVE = new ResultsPublication(0, 0, 4);
  private static final ResultsPublication MIXED = new ResultsPublication(3, 1, 0);

  @Test
  void onlyUnpublishedResultsBecomePreliminary() {
    assertDoesNotThrow(UNPUBLISHED::requireReadyForPreliminary);

    assertThrows(ElectionRuleException.class, WITHOUT_RESULTS::requireReadyForPreliminary);
    assertThrows(ElectionRuleException.class, PRELIMINARY::requireReadyForPreliminary);
    assertThrows(ElectionRuleException.class, DEFINITIVE::requireReadyForPreliminary);
    assertThrows(ElectionRuleException.class, MIXED::requireReadyForPreliminary);
  }

  @Test
  void onlyPreliminaryResultsBecomeFinal() {
    assertDoesNotThrow(PRELIMINARY::requireReadyForFinal);

    assertThrows(ElectionRuleException.class, WITHOUT_RESULTS::requireReadyForFinal);
    assertThrows(ElectionRuleException.class, UNPUBLISHED::requireReadyForFinal);
    assertThrows(ElectionRuleException.class, DEFINITIVE::requireReadyForFinal);
    assertThrows(ElectionRuleException.class, MIXED::requireReadyForFinal);
  }

  @Test
  void knowsWhetherTheElectionWasAlreadyTallied() {
    assertFalse(WITHOUT_RESULTS.hasResults());
    assertTrue(UNPUBLISHED.hasResults());
    assertTrue(DEFINITIVE.hasResults());
  }
}

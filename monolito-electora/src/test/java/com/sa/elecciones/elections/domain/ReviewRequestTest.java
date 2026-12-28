package com.sa.elecciones.elections.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ReviewRequestTest {
  @Test
  void aPendingRequestCanBeApprovedObservedOrRejected() {
    assertEquals(PoliticalState.APROBADO, afterReview(ReviewDecision.APROBAR, null));
    assertEquals(PoliticalState.OBSERVADO, afterReview(ReviewDecision.OBSERVAR, "Falta el logo"));
    assertEquals(PoliticalState.RECHAZADO, afterReview(ReviewDecision.RECHAZAR, "Datos falsos"));
  }

  @Test
  void observingOrRejectingRequiresAReason() {
    assertThrows(IllegalArgumentException.class, () -> afterReview(ReviewDecision.OBSERVAR, " "));
    assertThrows(IllegalArgumentException.class, () -> afterReview(ReviewDecision.RECHAZAR, null));
  }

  @Test
  void theDecisionIsRequired() {
    assertThrows(IllegalArgumentException.class, () -> afterReview(null, "Motivo"));
  }

  @Test
  void onlyPendingRequestsCanBeReviewed() {
    for (PoliticalState state : PoliticalState.values()) {
      if (state != PoliticalState.PENDIENTE) {
        ReviewRequest request = new ReviewRequest(state);
        assertThrows(ElectionRuleException.class,
            () -> request.review(ReviewDecision.APROBAR, null, ElectionState.CONFIGURACION));
        assertEquals(state, request.getState());
      }
    }
  }

  @Test
  void nothingIsReviewedAfterConfiguration() {
    ReviewRequest request = new ReviewRequest(PoliticalState.PENDIENTE);

    assertThrows(ElectionRuleException.class,
        () -> request.review(ReviewDecision.APROBAR, null, ElectionState.PROGRAMADA));
  }

  @Test
  void anObservedRequestIsPendingAgainOnceCorrected() {
    ReviewRequest request = new ReviewRequest(PoliticalState.OBSERVADO);

    request.correct();

    assertEquals(PoliticalState.PENDIENTE, request.getState());
  }

  @Test
  void onlyObservedRequestsCanBeCorrected() {
    ReviewRequest request = new ReviewRequest(PoliticalState.RECHAZADO);

    assertThrows(ElectionRuleException.class, request::correct);
  }

  private static PoliticalState afterReview(ReviewDecision decision, String reason) {
    ReviewRequest request = new ReviewRequest(PoliticalState.PENDIENTE);
    request.review(decision, reason, ElectionState.CONFIGURACION);
    return request.getState();
  }
}

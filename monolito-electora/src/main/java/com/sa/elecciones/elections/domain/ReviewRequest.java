package com.sa.elecciones.elections.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Solicitud de un partido o de una candidatura en revisión:
 * PENDIENTE -> APROBADO, OBSERVADO o RECHAZADO; OBSERVADO -> PENDIENTE al corregirla.
 * APROBADO y RECHAZADO son finales.
 */
@Getter
@AllArgsConstructor
public class ReviewRequest {
  private PoliticalState state;

  /** El revisor decide sobre una solicitud pendiente. */
  public void review(ReviewDecision decision, String reason, ElectionState electionState) {
    requireCanBeReviewed(electionState);
    if (decision == null) {
      throw new IllegalArgumentException("Review decision is required");
    }
    switch (decision) {
      case APROBAR -> approve();
      case OBSERVAR -> observe(reason);
      case RECHAZAR -> reject(reason);
    }
  }

  /** El representante corrige una solicitud observada, que vuelve a quedar pendiente. */
  public void correct() {
    if (state != PoliticalState.OBSERVADO) {
      throw new ElectionRuleException("Only an OBSERVADO request can be corrected");
    }
    state = PoliticalState.PENDIENTE;
  }

  private void approve() {
    state = PoliticalState.APROBADO;
  }

  private void observe(String reason) {
    requireReason(reason);
    state = PoliticalState.OBSERVADO;
  }

  private void reject(String reason) {
    requireReason(reason);
    state = PoliticalState.RECHAZADO;
  }

  private void requireCanBeReviewed(ElectionState electionState) {
    if (electionState != ElectionState.CONFIGURACION || state != PoliticalState.PENDIENTE) {
      throw new ElectionRuleException("Only pending requests in CONFIGURACION can be reviewed");
    }
  }

  private void requireReason(String reason) {
    if (reason == null || reason.isBlank()) {
      throw new IllegalArgumentException("A reason is required to observe or reject a request");
    }
  }
}

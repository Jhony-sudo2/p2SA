package com.sa.votacion.domain;

import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** La elección vista desde la votación: decide cuándo se puede votar y cuándo publicar resultados. */
@Getter
@AllArgsConstructor
public class Election {
  private final Long id;
  private final OffsetDateTime startDate;
  private final OffsetDateTime endDate;
  private final ElectionState state;

  /** Se puede votar desde la hora de inicio y hasta antes de la hora de cierre. */
  public void requireVotingOpen(OffsetDateTime evaluationDate) {
    if (state != ElectionState.ABIERTA) {
      throw new ElectionRuleException("Election is not open for voting");
    }
    boolean beforeStart = evaluationDate.isBefore(startDate);
    boolean beforeEnd = evaluationDate.isBefore(endDate);
    if (beforeStart || !beforeEnd) {
      throw new ElectionRuleException("Evaluation date is outside the voting period");
    }
  }

  public void requirePreliminaryPublicationAllowed(OffsetDateTime publicationDate) {
    if (state != ElectionState.CERRADA) {
      throw new ElectionRuleException("Preliminary results require a closed election");
    }
    if (publicationDate.isBefore(endDate)) {
      throw new ElectionRuleException("Preliminary results cannot be published before the election ends");
    }
  }

  public void requireFinalPublicationAllowed(OffsetDateTime publicationDate) {
    if (state != ElectionState.CERRADA) {
      throw new ElectionRuleException("Final results can only be published for a closed election");
    }
    if (publicationDate.isBefore(endDate)) {
      throw new ElectionRuleException("Final results cannot be published before the election ends");
    }
  }
}

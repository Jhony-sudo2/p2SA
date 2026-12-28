package com.sa.votacion.domain;

/**
 * Cuántos resultados de una elección hay en cada estado de publicación. Todos avanzan juntos:
 * SIN_PUBLICAR -> PRELIMINAR -> DEFINITIVO.
 */
public record ResultsPublication(long unpublished, long preliminary, long definitive) {

  public boolean hasResults() {
    return total() > 0;
  }

  /** SIN_PUBLICAR -> PRELIMINAR */
  public void requireReadyForPreliminary() {
    if (!hasResults() || unpublished != total()) {
      throw new ElectionRuleException(
          "All calculated results must be unpublished before preliminary publication");
    }
  }

  /** PRELIMINAR -> DEFINITIVO */
  public void requireReadyForFinal() {
    if (!hasResults() || preliminary != total()) {
      throw new ElectionRuleException("All results must be preliminary before final publication");
    }
  }

  private long total() {
    return unpublished + preliminary + definitive;
  }
}

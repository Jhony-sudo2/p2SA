package com.sa.votacion.feat.publishfinalresults.application.port.out;

import java.time.OffsetDateTime;

/** Avisa que los resultados definitivos ya son públicos. */
public interface IFinalResultsNotificationPort {
  void finalResultsPublished(
      Long electionId, Long publishedByUserId, OffsetDateTime publicationDate);
}

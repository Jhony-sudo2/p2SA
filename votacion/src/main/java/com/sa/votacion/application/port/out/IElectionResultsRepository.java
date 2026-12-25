package com.sa.votacion.application.port.out;

import com.sa.votacion.application.model.ElectionResultData;
import java.time.OffsetDateTime;
import java.util.List;

public interface IElectionResultsRepository {
  List<ElectionResultData> saveCalculatedResults(List<ElectionResultData> results);

  List<ElectionResultData> findByElectionAndScope(
      Long electionId, String scope, String scopeCode);

  long countByElectionAndPublicationState(Long electionId, String publicationState);

  int publishPreliminaryResults(Long electionId, OffsetDateTime publishedAt);

  int publishFinalResults(Long electionId, OffsetDateTime publishedAt);
}

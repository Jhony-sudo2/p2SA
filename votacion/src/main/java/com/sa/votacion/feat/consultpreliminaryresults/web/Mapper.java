package com.sa.votacion.feat.consultpreliminaryresults.web;

import com.sa.votacion.application.model.ElectionResultData;
import com.sa.votacion.application.model.PublishedElectionResultsData;
import com.sa.votacion.feat.consultpreliminaryresults.application.ConsultPreliminaryResultsQuery;
import com.sa.votacion.feat.consultpreliminaryresults.application.ConsultPreliminaryResultsResult;
import java.util.List;

public final class Mapper {
  private Mapper() {}

  public static ConsultPreliminaryResultsQuery toQuery(ConsultPreliminaryResultsRequest request) {
    return new ConsultPreliminaryResultsQuery(
        request.electionId(), request.scope(), request.scopeCode());
  }

  public static ConsultPreliminaryResultsResponse toResponse(ConsultPreliminaryResultsResult useCaseResult) {
    PublishedElectionResultsData result = useCaseResult.results();
    List<ConsultPreliminaryResultsResponse.OfficeResults> offices = result.results().stream()
        .map(Mapper::toOffice)
        .toList();
    return new ConsultPreliminaryResultsResponse(
        result.electionId(), result.electionCode(), result.electionName(), result.scope(),
        result.scopeCode(), result.publicationState(), offices);
  }

  private static ConsultPreliminaryResultsResponse.OfficeResults toOffice(ElectionResultData result) {
    return new ConsultPreliminaryResultsResponse.OfficeResults(
        result.publicOffice().name(), result.blankVotes(), result.blankPercentage(),
        result.totalVotes(), result.calculatedAt(), result.publishedAt(), result.details().stream()
            .map(detail -> new ConsultPreliminaryResultsResponse.CandidateVotes(
                detail.candidacyId(), detail.votes(), detail.percentage()))
            .toList());
  }
}

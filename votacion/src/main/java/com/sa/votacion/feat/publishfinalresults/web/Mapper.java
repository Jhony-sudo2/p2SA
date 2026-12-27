package com.sa.votacion.feat.publishfinalresults.web;

import com.sa.votacion.feat.publishfinalresults.application.PublishFinalResultsCommand;
import com.sa.votacion.feat.publishfinalresults.application.PublishFinalResultsResult;

public final class Mapper {
  private Mapper() {}

  public static PublishFinalResultsCommand toCommand(
      Long electionId, Long publishedByUserId, PublishFinalResultsRequest request) {
    return new PublishFinalResultsCommand(
        electionId, publishedByUserId, request.publicationDate());
  }

  public static PublishFinalResultsResponse toResponse(PublishFinalResultsResult result) {
    return new PublishFinalResultsResponse(
        result.electionId(), "DEFINITIVO", result.publishedResultRows(), result.publishedAt());
  }
}

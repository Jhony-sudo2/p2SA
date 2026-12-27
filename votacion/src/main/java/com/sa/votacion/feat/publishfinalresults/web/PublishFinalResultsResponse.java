package com.sa.votacion.feat.publishfinalresults.web;

import java.time.OffsetDateTime;

public record PublishFinalResultsResponse(
    Long electionId, String publicationState, int publishedResultRows, OffsetDateTime publishedAt) {}

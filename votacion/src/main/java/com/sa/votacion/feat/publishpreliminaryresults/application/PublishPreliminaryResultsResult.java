package com.sa.votacion.feat.publishpreliminaryresults.application;

import java.time.OffsetDateTime;

public record PublishPreliminaryResultsResult(Long electionId, int publishedResultRows, OffsetDateTime publishedAt) {}

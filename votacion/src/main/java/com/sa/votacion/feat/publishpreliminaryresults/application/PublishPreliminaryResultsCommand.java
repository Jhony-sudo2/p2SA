package com.sa.votacion.feat.publishpreliminaryresults.application;

import java.time.OffsetDateTime;

public record PublishPreliminaryResultsCommand(Long electionId, OffsetDateTime publicationDate) {}

package com.sa.votacion.feat.publishfinalresults.application;

import java.time.OffsetDateTime;

public record PublishFinalResultsCommand(
    Long electionId, Long publishedByUserId, OffsetDateTime publicationDate) {}

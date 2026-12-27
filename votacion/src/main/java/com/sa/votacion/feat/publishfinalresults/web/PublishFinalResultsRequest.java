package com.sa.votacion.feat.publishfinalresults.web;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public record PublishFinalResultsRequest(@NotNull OffsetDateTime publicationDate) {}

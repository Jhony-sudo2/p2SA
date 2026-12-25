package com.sa.votacion.feat.closetally.application;

import java.time.OffsetDateTime;

public record CloseAndTallyResult(Long electionId, int calculatedResults, OffsetDateTime calculatedAt) {}

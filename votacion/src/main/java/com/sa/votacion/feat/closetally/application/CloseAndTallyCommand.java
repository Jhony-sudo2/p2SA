package com.sa.votacion.feat.closetally.application;

import java.time.OffsetDateTime;

public record CloseAndTallyCommand(Long electionId, OffsetDateTime evaluationDate) {}

package com.sa.votacion.feat.closetally.application;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CloseAndTallyCommand(
    UUID eventId, Long electionId, OffsetDateTime evaluationDate) {}

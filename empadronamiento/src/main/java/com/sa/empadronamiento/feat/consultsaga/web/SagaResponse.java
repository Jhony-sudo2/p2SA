package com.sa.empadronamiento.feat.consultsaga.web;

import com.sa.empadronamiento.domain.SagaState;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SagaResponse(
    UUID sagaId,
    Long electionId,
    Long userId,
    SagaState state,
    Long electoralTableId,
    String failureReason,
    int releaseAttempts,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt) {}

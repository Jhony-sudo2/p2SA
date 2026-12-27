package com.sa.empadronamiento.feat.consultsaga.web;

import com.sa.empadronamiento.domain.SagaState;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que ve el ciudadano de su solicitud. */
public record RegistrationRequestResponse(
    UUID sagaId,
    Long electionId,
    SagaState state,
    String failureReason,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt) {}

package com.sa.votacion.feat.closetally.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que este servicio usa del evento que publica el monolito. */
public record EleccionCerradaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    OffsetDateTime evaluationDate) {}

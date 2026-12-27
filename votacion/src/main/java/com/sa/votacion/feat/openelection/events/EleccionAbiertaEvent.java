package com.sa.votacion.feat.openelection.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que este servicio usa del evento que publica el monolito. */
public record EleccionAbiertaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    OffsetDateTime evaluationDate) {}

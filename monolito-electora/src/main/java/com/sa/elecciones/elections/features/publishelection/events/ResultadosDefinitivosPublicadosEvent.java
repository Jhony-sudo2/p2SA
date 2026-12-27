package com.sa.elecciones.elections.features.publishelection.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que el monolito usa del evento que publica el servicio de votación. */
public record ResultadosDefinitivosPublicadosEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    Long publishedByUserId,
    OffsetDateTime publicationDate) {}

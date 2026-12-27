package com.sa.votacion.infrastructure.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Contrato público del evento que se envía por RabbitMQ. */
public record ResultadosDefinitivosPublicadosEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    Long publishedByUserId,
    OffsetDateTime publicationDate) {
  public static final String TYPE = "ResultadosDefinitivosPublicados";
  public static final int VERSION = 1;
}

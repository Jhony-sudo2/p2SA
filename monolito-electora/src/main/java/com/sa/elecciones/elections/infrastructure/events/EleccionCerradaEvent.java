package com.sa.elecciones.elections.infrastructure.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Contrato público del evento que se envía por RabbitMQ. */
public record EleccionCerradaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    OffsetDateTime evaluationDate) {
  public static final String TYPE = "EleccionCerrada";
  public static final int VERSION = 1;
}

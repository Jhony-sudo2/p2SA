package com.sa.elecciones.elections.infrastructure.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Contrato público del evento que se envía por RabbitMQ. */
public record RevisionResueltaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long recipientUserId,
    String itemType,
    Long itemId,
    String state,
    String reason) {
  public static final String TYPE = "RevisionResuelta";
  public static final int VERSION = 1;
}

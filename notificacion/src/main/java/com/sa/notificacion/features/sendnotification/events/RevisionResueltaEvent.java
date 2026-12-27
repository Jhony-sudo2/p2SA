package com.sa.notificacion.features.sendnotification.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que este servicio usa del evento que publica el monolito. */
public record RevisionResueltaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long recipientUserId,
    String itemType,
    Long itemId,
    String state,
    String reason) {}

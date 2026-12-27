package com.sa.notificacion.features.sendnotification.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que este servicio usa del evento que publica empadronamiento. */
public record EmpadronamientoConfirmadoEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long registrationId,
    Long electionId,
    Long userId,
    String pollingStationCode,
    String electoralTableCode,
    OffsetDateTime registeredAt) {}

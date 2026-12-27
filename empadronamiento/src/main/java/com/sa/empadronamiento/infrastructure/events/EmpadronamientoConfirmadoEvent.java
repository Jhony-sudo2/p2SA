package com.sa.empadronamiento.infrastructure.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Contrato público del evento. No lleva CUI, nombre ni correo del ciudadano. */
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
    OffsetDateTime registeredAt) {
  public static final String TYPE = "EmpadronamientoConfirmado";
  public static final int VERSION = 1;
}

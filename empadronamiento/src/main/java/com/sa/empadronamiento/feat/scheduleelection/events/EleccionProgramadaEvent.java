package com.sa.empadronamiento.feat.scheduleelection.events;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Lo que este servicio usa del evento que publica el monolito. */
public record EleccionProgramadaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    String code,
    String name,
    OffsetDateTime voterRegistrationDeadline,
    OffsetDateTime startDate) {}

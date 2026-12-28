package com.sa.elecciones.elections.infrastructure.events;

import com.sa.elecciones.elections.features.changeelectionstate.application.BallotCandidacyData;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Contrato público del evento que se envía por RabbitMQ. */
public record EleccionProgramadaEvent(
    UUID eventId,
    String type,
    int version,
    OffsetDateTime occurredAt,
    Long electionId,
    String code,
    String name,
    OffsetDateTime voterRegistrationDeadline,
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    OffsetDateTime evaluationDate,
    List<BallotCandidacyData> candidacies) {
  public static final String TYPE = "EleccionProgramada";
  public static final int VERSION = 1;
}

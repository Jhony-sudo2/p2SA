package com.sa.votacion.feat.scheduleelection.events;

import com.sa.votacion.domain.PublicOffice;
import java.time.OffsetDateTime;
import java.util.List;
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
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    List<BallotCandidacy> candidacies) {

  /** El municipio y su departamento solo existen en las candidaturas de alcaldía. */
  public record BallotCandidacy(
      Long id,
      String partyCode,
      String candidateCui,
      PublicOffice publicOffice,
      String municipalityCode,
      String departmentCode,
      String photoFileId) {}
}

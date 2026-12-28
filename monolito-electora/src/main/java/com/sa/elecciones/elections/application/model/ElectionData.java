package com.sa.elecciones.elections.application.model;

import com.sa.elecciones.elections.domain.Election;
import com.sa.elecciones.elections.domain.ElectionState;
import java.time.OffsetDateTime;

public record ElectionData(
    Long id,
    String code,
    String name,
    OffsetDateTime partyRegistrationDeadline,
    OffsetDateTime candidacyRegistrationDeadline,
    OffsetDateTime voterRegistrationDeadline,
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt,
    ElectionState state) {
  public static ElectionData from(Election election) {
    return new ElectionData(election.getId(), election.getCode(), election.getName(),
        election.getPartyRegistrationDeadline(), election.getCandidacyRegistrationDeadline(),
        election.getVoterRegistrationDeadline(), election.getStartDate(), election.getEndDate(),
        election.getCreatedAt(), election.getUpdatedAt(), election.getState());
  }

  public Election toDomain() {
    return new Election(id, code, name, partyRegistrationDeadline, candidacyRegistrationDeadline,
        voterRegistrationDeadline, startDate, endDate, createdAt, updatedAt, state);
  }
}

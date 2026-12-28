package com.sa.votacion.application.model;

import com.sa.votacion.domain.Election;
import com.sa.votacion.domain.ElectionState;
import java.time.OffsetDateTime;

/** Copia local de la elección; su dueño es el monolito electoral. */
public record ElectionData(
    Long id,
    String code,
    String name,
    OffsetDateTime startDate,
    OffsetDateTime endDate,
    ElectionState state) {
  public Election toDomain() {
    return new Election(id, startDate, endDate, state);
  }
}

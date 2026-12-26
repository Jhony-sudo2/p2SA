package com.sa.empadronamiento.application.model;

import com.sa.empadronamiento.domain.ElectionState;
import java.time.OffsetDateTime;

/** Copia local de la elección; su dueño es el monolito electoral. */
public record ElectionData(
    Long id,
    String code,
    String name,
    OffsetDateTime voterRegistrationDeadline,
    OffsetDateTime startDate,
    ElectionState state) {}

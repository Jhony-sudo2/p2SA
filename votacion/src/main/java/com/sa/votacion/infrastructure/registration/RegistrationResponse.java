package com.sa.votacion.infrastructure.registration;

import java.time.OffsetDateTime;

public record RegistrationResponse(
    Long id,
    Long electionId,
    Long userId,
    Long electoralTableId,
    String departmentCode,
    String municipalityCode,
    boolean enabledAtRegistration,
    OffsetDateTime registeredAt) {}

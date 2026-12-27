package com.sa.empadronamiento.feat.consultpadron.web;

import java.time.OffsetDateTime;

public record PadronRegistrationResponse(
    Long id,
    Long electionId,
    Long userId,
    Long electoralTableId,
    String departmentCode,
    String municipalityCode,
    boolean enabledAtRegistration,
    OffsetDateTime registeredAt) {}

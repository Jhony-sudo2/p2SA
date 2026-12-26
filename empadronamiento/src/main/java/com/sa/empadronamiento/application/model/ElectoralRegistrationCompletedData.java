package com.sa.empadronamiento.application.model;

import java.time.OffsetDateTime;

public record ElectoralRegistrationCompletedData(
    Long registrationId,
    Long electionId,
    Long recipientUserId,
    String municipalityCode,
    String pollingStationCode,
    String electoralTableCode,
    OffsetDateTime registeredAt) {}

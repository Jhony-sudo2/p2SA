package com.sa.empadronamiento.feat.consultelectoralroll.application;

public record ConsultElectoralRollQuery(
    Long electionId,
    String departmentCode,
    String municipalityCode,
    Long pollingStationId,
    Long electoralTableId,
    int page,
    int size) {}

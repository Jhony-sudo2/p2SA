package com.sa.empadronamiento.infrastructure.election;

public record PollingStationResponse(
    Long id,
    String code,
    String name,
    String address,
    String departmentCode,
    String municipalityCode) {}

package com.sa.elecciones.elections.features.consultelectoralstructure.web;

public record PollingStationResponse(
    Long id,
    String code,
    String name,
    String address,
    String departmentCode,
    String municipalityCode) {}

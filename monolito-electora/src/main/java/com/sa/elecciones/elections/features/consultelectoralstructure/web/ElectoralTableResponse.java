package com.sa.elecciones.elections.features.consultelectoralstructure.web;

public record ElectoralTableResponse(
    Long id, Long pollingStationId, String stationCode, String code, Integer capacity) {}

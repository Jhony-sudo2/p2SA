package com.sa.empadronamiento.infrastructure.election;

public record ElectoralTableResponse(
    Long id, Long pollingStationId, String stationCode, String code, Integer capacity) {}

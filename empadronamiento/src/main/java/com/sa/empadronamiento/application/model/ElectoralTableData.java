package com.sa.empadronamiento.application.model;

public record ElectoralTableData(
    Long id, Long pollingStationId, String stationCode, String code, Integer capacity) {}

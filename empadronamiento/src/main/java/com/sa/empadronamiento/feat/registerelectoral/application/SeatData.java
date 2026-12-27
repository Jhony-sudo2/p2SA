package com.sa.empadronamiento.feat.registerelectoral.application;

public record SeatData(
    Long electoralTableId, String tableCode, Long pollingStationId, String stationCode) {}

package com.sa.empadronamiento.infrastructure.election;

import java.util.UUID;

public record ReserveSeatResponse(
    UUID sagaId, Long electoralTableId, String tableCode, Long pollingStationId, String stationCode) {}

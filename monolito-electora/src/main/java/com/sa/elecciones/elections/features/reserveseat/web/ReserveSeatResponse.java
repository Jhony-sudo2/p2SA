package com.sa.elecciones.elections.features.reserveseat.web;

import java.util.UUID;

public record ReserveSeatResponse(
    UUID sagaId, Long electoralTableId, String tableCode, Long pollingStationId, String stationCode) {}

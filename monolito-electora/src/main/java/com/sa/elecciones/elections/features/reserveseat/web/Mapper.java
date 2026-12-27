package com.sa.elecciones.elections.features.reserveseat.web;

import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatCommand;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatResult;
import java.util.UUID;

final class Mapper {
  private Mapper() {}

  static ReserveSeatCommand toCommand(UUID sagaId, ReserveSeatRequest request) {
    return new ReserveSeatCommand(sagaId, request.electionId(), request.municipalityCode());
  }

  static ReserveSeatResponse toResponse(ReserveSeatResult result) {
    ElectoralTableData table = result.table();
    return new ReserveSeatResponse(result.sagaId(), table.id(), table.code(),
        table.pollingStationId(), table.stationCode());
  }
}

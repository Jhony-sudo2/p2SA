package com.sa.elecciones.elections.features.consultelectoralstructure.web;

import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.application.model.PollingStationData;

public final class Mapper {
  private Mapper() {}

  public static ElectoralTableResponse toResponse(ElectoralTableData table) {
    return new ElectoralTableResponse(
        table.id(), table.pollingStationId(), table.stationCode(), table.code(), table.capacity());
  }

  public static PollingStationResponse toResponse(PollingStationData station) {
    return new PollingStationResponse(
        station.id(), station.code(), station.name(), station.address(),
        station.departmentCode(), station.municipalityCode());
  }
}

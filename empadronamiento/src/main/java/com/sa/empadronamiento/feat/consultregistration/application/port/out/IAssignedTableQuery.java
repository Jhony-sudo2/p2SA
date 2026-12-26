package com.sa.empadronamiento.feat.consultregistration.application.port.out;

import com.sa.empadronamiento.application.model.ElectoralTableData;
import com.sa.empadronamiento.application.model.PollingStationData;
import java.util.Optional;

public interface IAssignedTableQuery {
  Optional<ElectoralTableData> findTableById(Long tableId);

  Optional<PollingStationData> findStationById(Long stationId);
}

package com.sa.empadronamiento.feat.consultelectoralroll.application.port.out;

import com.sa.empadronamiento.application.model.ElectoralTableData;
import com.sa.empadronamiento.application.model.PollingStationData;
import java.util.List;

public interface IElectoralStructureQuery {
  List<PollingStationData> findStationsByElectionId(Long electionId);

  List<ElectoralTableData> findTablesByElectionId(Long electionId);
}

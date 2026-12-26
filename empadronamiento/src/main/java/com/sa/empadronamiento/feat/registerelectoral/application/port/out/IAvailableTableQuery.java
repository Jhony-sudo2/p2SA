package com.sa.empadronamiento.feat.registerelectoral.application.port.out;

import com.sa.empadronamiento.application.model.ElectoralTableData;
import java.util.List;

public interface IAvailableTableQuery {
  List<ElectoralTableData> findAvailableTables(Long electionId, String municipalityCode);
}

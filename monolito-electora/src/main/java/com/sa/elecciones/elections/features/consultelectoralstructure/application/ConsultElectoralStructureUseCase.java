package com.sa.elecciones.elections.features.consultelectoralstructure.application;

import com.sa.elecciones.elections.application.api.IElection;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import java.util.List;
import org.springframework.stereotype.Service;

/** Consultas de centros y mesas para los demás servicios. */
@Service
public class ConsultElectoralStructureUseCase {
  private final IElection elections;

  public ConsultElectoralStructureUseCase(IElection elections) {
    this.elections = elections;
  }

  public List<ElectoralTableData> findTables(Long electionId) {
    return elections.findTablesByElectionId(electionId);
  }

  public List<ElectoralTableData> findAvailableTables(Long electionId, String municipalityCode) {
    return elections.findTablesByElectionIdAndMunicipalityCode(electionId, municipalityCode);
  }

  public List<PollingStationData> findStations(Long electionId) {
    return elections.findStationsByElectionId(electionId);
  }

  public ElectoralTableData findTable(Long tableId) {
    return elections.findTableById(tableId)
        .orElseThrow(() -> new ElectionNotFoundException("Electoral table not found"));
  }

  public PollingStationData findStation(Long stationId) {
    return elections.findStationById(stationId)
        .orElseThrow(() -> new ElectionNotFoundException("Polling station not found"));
  }
}

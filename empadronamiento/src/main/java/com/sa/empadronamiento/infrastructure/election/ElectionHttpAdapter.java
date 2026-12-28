package com.sa.empadronamiento.infrastructure.election;

import com.sa.empadronamiento.application.model.ElectoralTableData;
import com.sa.empadronamiento.application.model.PollingStationData;
import com.sa.empadronamiento.feat.consultelectoralroll.application.port.out.IElectoralStructureQuery;
import com.sa.empadronamiento.feat.consultregistration.application.port.out.IAssignedTableQuery;
import com.sa.empadronamiento.infrastructure.http.RemoteCalls;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ElectionHttpAdapter
    implements IAssignedTableQuery, IElectoralStructureQuery {
  private final ElectionClient client;
  private final RemoteCalls remoteCalls;

  public ElectionHttpAdapter(ElectionClient client, RemoteCalls remoteCalls) {
    this.client = client;
    this.remoteCalls = remoteCalls;
  }

  @Override
  public List<ElectoralTableData> findTablesByElectionId(Long electionId) {
    return remoteCalls.call(() -> client.findTables(electionId)).stream()
        .map(this::toData).toList();
  }

  @Override
  public List<PollingStationData> findStationsByElectionId(Long electionId) {
    return remoteCalls.call(() -> client.findStations(electionId)).stream()
        .map(this::toData).toList();
  }

  @Override
  public Optional<ElectoralTableData> findTableById(Long tableId) {
    return remoteCalls.find(() -> client.findTable(tableId)).map(this::toData);
  }

  @Override
  public Optional<PollingStationData> findStationById(Long stationId) {
    return remoteCalls.find(() -> client.findStation(stationId)).map(this::toData);
  }

  private ElectoralTableData toData(ElectoralTableResponse table) {
    return new ElectoralTableData(
        table.id(), table.pollingStationId(), table.stationCode(), table.code(), table.capacity());
  }

  private PollingStationData toData(PollingStationResponse station) {
    return new PollingStationData(
        station.id(), station.code(), station.name(), station.address(),
        station.departmentCode(), station.municipalityCode());
  }
}

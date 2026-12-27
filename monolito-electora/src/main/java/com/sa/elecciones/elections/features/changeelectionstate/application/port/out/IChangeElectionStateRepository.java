package com.sa.elecciones.elections.features.changeelectionstate.application.port.out;

import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import com.sa.elecciones.elections.domain.PublicOffice;
import java.util.List;

public interface IChangeElectionStateRepository {
  boolean hasApprovedOffice(Long electionId, PublicOffice office, String municipalityCode);

  boolean hasApprovedPresidency(Long electionId);

  List<PollingStationData> findStationsByElectionId(Long electionId);

  List<CandidacyData> findApprovedCandidaciesByElectionId(Long electionId);

  boolean hasAnyStation(Long electionId);

  boolean everyStationHasTable(Long electionId);
}

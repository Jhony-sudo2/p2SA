package com.sa.elecciones.elections.application.api;

import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import java.util.List;
import java.util.Optional;


public interface IElection {
    Optional<ElectionData> findElectionById(Long id);
    Optional<ElectionData> findElectionByIdForUpdate(Long id);
    List<ElectoralTableData> findTablesByElectionIdAndMunicipalityCode(Long electionId, String municipalityCode);
    Optional<ElectoralTableData> findTableById(Long id);
    Optional<PollingStationData> findStationById(Long id);
    List<PollingStationData> findStationsByElectionId(Long electionId);
    List<ElectoralTableData> findTablesByElectionId(Long electionId);
    List<CandidacyData> findApprovedCandidaciesByElectionId(Long electionId);
}

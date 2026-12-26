package com.sa.votacion.application.port.out;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import java.util.List;
import java.util.Optional;

public interface IElectionQueryRepository {
  Optional<ElectionData> findElectionById(Long electionId);

  Optional<ElectionData> findElectionByIdForUpdate(Long electionId);

  List<CandidacyData> findApprovedCandidaciesByElectionId(Long electionId);
}

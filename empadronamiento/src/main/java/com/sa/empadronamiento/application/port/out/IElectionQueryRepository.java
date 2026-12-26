package com.sa.empadronamiento.application.port.out;

import com.sa.empadronamiento.application.model.ElectionData;
import java.util.Optional;

public interface IElectionQueryRepository {
  Optional<ElectionData> findElectionById(Long electionId);
}

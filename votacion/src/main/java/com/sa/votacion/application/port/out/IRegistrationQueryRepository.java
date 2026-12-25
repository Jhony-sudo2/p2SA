package com.sa.votacion.application.port.out;

import com.sa.votacion.application.model.RegisterElectoralData;
import java.util.Optional;

public interface IRegistrationQueryRepository {
  Optional<RegisterElectoralData> findByElectionIdAndUserId(Long electionId, Long userId);
}

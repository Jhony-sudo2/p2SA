package com.sa.empadronamiento.feat.consultregistration.application.port.out;

import com.sa.empadronamiento.application.model.RegisterElectoralData;
import java.util.Optional;

public interface IRegistrationQueryRepository {
  Optional<RegisterElectoralData> findByElectionIdAndUserId(Long electionId, Long userId);
}

package com.sa.empadronamiento.feat.registerelectoral.application.port.out;

import com.sa.empadronamiento.application.model.RegisterElectoralData;

public interface IRegisterElectoralRepository {
    boolean existsByElectionIdAndUserId(Long electionId, Long userId);

    RegisterElectoralData save(RegisterElectoralData registerElectoralData);
}

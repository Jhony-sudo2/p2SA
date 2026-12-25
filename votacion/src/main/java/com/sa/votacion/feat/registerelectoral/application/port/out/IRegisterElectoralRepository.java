package com.sa.votacion.feat.registerelectoral.application.port.out;

import com.sa.votacion.application.model.RegisterElectoralData;

public interface IRegisterElectoralRepository {
    boolean existsByElectionIdAndUserId(Long electionId, Long userId);

    RegisterElectoralData save(RegisterElectoralData registerElectoralData);
}

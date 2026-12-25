package com.sa.votacion.feat.consultelectoralroll.application.port.out;

import com.sa.votacion.application.model.RegisterElectoralData;
import java.util.List;

public interface IConsultElectoralRollRepository {
  List<RegisterElectoralData> findRegistrationsByElectionId(Long electionId);
}

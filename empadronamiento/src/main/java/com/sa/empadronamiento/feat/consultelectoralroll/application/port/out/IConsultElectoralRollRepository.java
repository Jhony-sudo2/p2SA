package com.sa.empadronamiento.feat.consultelectoralroll.application.port.out;

import com.sa.empadronamiento.application.model.RegisterElectoralData;
import java.util.List;

public interface IConsultElectoralRollRepository {
  List<RegisterElectoralData> findRegistrationsByElectionId(Long electionId);
}

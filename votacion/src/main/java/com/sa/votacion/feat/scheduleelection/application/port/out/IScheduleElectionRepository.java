package com.sa.votacion.feat.scheduleelection.application.port.out;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import java.util.List;

public interface IScheduleElectionRepository {
  void saveScheduledElection(ElectionData election, List<CandidacyData> ballot);
}

package com.sa.empadronamiento.feat.scheduleelection.application.port.out;

import com.sa.empadronamiento.application.model.ElectionData;

public interface IScheduleElectionRepository {
  void saveScheduledElection(ElectionData election);
}

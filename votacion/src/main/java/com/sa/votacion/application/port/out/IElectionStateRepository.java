package com.sa.votacion.application.port.out;

import com.sa.votacion.domain.ElectionState;

public interface IElectionStateRepository {
  void changeState(Long electionId, ElectionState state);
}

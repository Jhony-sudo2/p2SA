package com.sa.votacion.feat.castvote.application.port.out;

import com.sa.votacion.application.model.VoterParticipationData;
import com.sa.votacion.domain.Ballot;

public interface ICastVoteRepository {
  boolean hasVoterParticipated(Long electionId, Long userId);

  void saveParticipationAndAnonymousBallot(
      VoterParticipationData participation, Ballot ballot);
}

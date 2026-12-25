package com.sa.votacion.feat.castvote.application.port.out;

import com.sa.votacion.application.model.BallotSelectionData;
import com.sa.votacion.application.model.VoterParticipationData;
import java.util.List;

public interface ICastVoteRepository {
  boolean hasVoterParticipated(Long electionId, Long userId);

  void saveParticipationAndAnonymousBallot(
      VoterParticipationData participation, String municipalityCode,
      List<BallotSelectionData> selections);
}

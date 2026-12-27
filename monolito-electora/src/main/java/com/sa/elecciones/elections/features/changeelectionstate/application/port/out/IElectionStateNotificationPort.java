package com.sa.elecciones.elections.features.changeelectionstate.application.port.out;

import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.features.changeelectionstate.application.BallotCandidacyData;
import java.time.OffsetDateTime;
import java.util.List;

/** Avisa a los demás servicios de los cambios de estado de una elección. */
public interface IElectionStateNotificationPort {
  void electionScheduled(
      ElectionData election, List<BallotCandidacyData> candidacies, OffsetDateTime evaluationDate);

  void electionOpened(Long electionId, OffsetDateTime evaluationDate);

  void electionClosed(Long electionId, OffsetDateTime evaluationDate);
}

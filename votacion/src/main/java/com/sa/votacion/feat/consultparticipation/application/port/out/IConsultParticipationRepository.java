package com.sa.votacion.feat.consultparticipation.application.port.out;

import com.sa.votacion.application.model.ParticipationCountData;
import java.util.List;

public interface IConsultParticipationRepository {
  List<ParticipationCountData> findParticipationCounts(Long electionId);
}

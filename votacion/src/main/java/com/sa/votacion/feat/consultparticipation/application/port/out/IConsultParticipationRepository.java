package com.sa.votacion.feat.consultparticipation.application.port.out;

import java.util.Map;

public interface IConsultParticipationRepository {
  /** Cada participación guarda una sola papeleta, así que se cuentan las papeletas del municipio. */
  Map<String, Long> countParticipantsByMunicipality(Long electionId);
}

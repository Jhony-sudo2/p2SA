package com.sa.votacion.feat.consultparticipation.application.port.out;

import com.sa.votacion.feat.consultparticipation.application.RegisteredVotersData;
import java.util.List;

/** Empadronados por municipio; su dueño es el servicio de empadronamiento. */
public interface IRegisteredVotersQuery {
  List<RegisteredVotersData> countRegisteredVoters(Long electionId);
}

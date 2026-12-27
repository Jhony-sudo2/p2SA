package com.sa.empadronamiento.feat.consultpadron.application.port.out;

import com.sa.empadronamiento.feat.consultpadron.application.RegisteredVotersData;
import java.util.List;

public interface IRegisteredVotersRepository {
  List<RegisteredVotersData> countByMunicipality(Long electionId);
}

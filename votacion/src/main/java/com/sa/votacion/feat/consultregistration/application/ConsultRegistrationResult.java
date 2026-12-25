package com.sa.votacion.feat.consultregistration.application;

import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import com.sa.votacion.application.model.RegisterElectoralData;

public record ConsultRegistrationResult(
    RegisterElectoralData registration,
    ElectionData election,
    PollingStationData station,
    ElectoralTableData table) {}

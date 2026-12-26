package com.sa.empadronamiento.feat.consultregistration.application;

import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.model.ElectoralTableData;
import com.sa.empadronamiento.application.model.PollingStationData;
import com.sa.empadronamiento.application.model.RegisterElectoralData;

public record ConsultRegistrationResult(
    RegisterElectoralData registration,
    ElectionData election,
    PollingStationData station,
    ElectoralTableData table) {}

package com.sa.elecciones.elections.features.reserveseat.application;

import com.sa.elecciones.elections.application.model.ElectoralTableData;
import java.util.UUID;

public record ReserveSeatResult(UUID sagaId, ElectoralTableData table) {}

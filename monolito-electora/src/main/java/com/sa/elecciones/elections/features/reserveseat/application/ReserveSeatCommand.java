package com.sa.elecciones.elections.features.reserveseat.application;

import java.util.UUID;

public record ReserveSeatCommand(UUID sagaId, Long electionId, String municipalityCode) {}

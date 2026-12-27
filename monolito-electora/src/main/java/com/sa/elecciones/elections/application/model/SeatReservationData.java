package com.sa.elecciones.elections.application.model;

import com.sa.elecciones.elections.domain.SeatReservationState;
import java.util.UUID;

/** {@code electoralTableId} es nulo si la SAGA se liberó antes de llegar a reservar. */
public record SeatReservationData(
    UUID sagaId, Long electoralTableId, SeatReservationState state) {}

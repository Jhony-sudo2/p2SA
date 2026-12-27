package com.sa.elecciones.elections.features.reserveseat.application.port.out;

import com.sa.elecciones.elections.application.model.SeatReservationData;
import java.util.Optional;
import java.util.UUID;

public interface ISeatReservationRepository {
  /** Hace esperar a otra operación de la misma SAGA hasta que termine la transacción actual. */
  void lockSaga(UUID sagaId);

  Optional<SeatReservationData> findBySagaId(UUID sagaId);

  void save(SeatReservationData reservation);

  void returnSeat(Long electoralTableId);
}

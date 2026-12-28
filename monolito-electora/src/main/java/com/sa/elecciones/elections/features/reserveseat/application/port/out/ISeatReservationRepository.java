package com.sa.elecciones.elections.features.reserveseat.application.port.out;

import com.sa.elecciones.elections.application.model.SeatReservationData;
import com.sa.elecciones.elections.domain.ElectoralTable;
import java.util.Optional;
import java.util.UUID;

public interface ISeatReservationRepository {
  /** Hace esperar a otra operación de la misma SAGA hasta que termine la transacción actual. */
  void lockSaga(UUID sagaId);

  Optional<SeatReservationData> findBySagaId(UUID sagaId);

  void save(SeatReservationData reservation);

  /** Lee la mesa y la bloquea: nadie más cambia sus lugares hasta que termine la transacción. */
  ElectoralTable findTableForUpdate(Long electoralTableId);

  void saveAvailableSeats(ElectoralTable table);
}

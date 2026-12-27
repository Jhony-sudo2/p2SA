package com.sa.elecciones.elections.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatReservationRepository extends JpaRepository<SeatReservationEntity, UUID> {
  /** Bloqueo por SAGA que PostgreSQL suelta al terminar la transacción; sirve aunque no haya fila. */
  @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(:sagaId, 0))",
      nativeQuery = true)
  Integer lockSaga(@Param("sagaId") String sagaId);
}

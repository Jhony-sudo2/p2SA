package com.sa.elecciones.elections.infrastructure.persistence;

import com.sa.elecciones.elections.application.model.SeatReservationData;
import com.sa.elecciones.elections.features.reserveseat.application.port.out.ISeatReservationRepository;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class SeatReservationPersistenceAdapter implements ISeatReservationRepository {
  private final SeatReservationRepository reservations;
  private final ElectoralTableRepository tables;

  public SeatReservationPersistenceAdapter(
      SeatReservationRepository reservations, ElectoralTableRepository tables) {
    this.reservations = reservations;
    this.tables = tables;
  }

  @Override
  public void lockSaga(UUID sagaId) {
    reservations.lockSaga(sagaId.toString());
  }

  @Override
  public Optional<SeatReservationData> findBySagaId(UUID sagaId) {
    return reservations.findById(sagaId).map(entity -> new SeatReservationData(
        entity.getSagaId(), entity.getElectoralTableId(), entity.getState()));
  }

  @Override
  public void save(SeatReservationData data) {
    OffsetDateTime now = OffsetDateTime.now();
    SeatReservationEntity entity = reservations.findById(data.sagaId()).orElseGet(() -> {
      SeatReservationEntity created = new SeatReservationEntity();
      created.setSagaId(data.sagaId());
      created.setCreatedAt(now);
      return created;
    });
    entity.setElectoralTableId(data.electoralTableId());
    entity.setState(data.state());
    entity.setUpdatedAt(now);
    reservations.save(entity);
  }

  @Override
  public void returnSeat(Long electoralTableId) {
    if (tables.returnSeat(electoralTableId) != 1) {
      throw new IllegalStateException("Electoral table not found while releasing a seat");
    }
  }
}

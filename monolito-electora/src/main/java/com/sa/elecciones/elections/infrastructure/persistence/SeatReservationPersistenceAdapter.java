package com.sa.elecciones.elections.infrastructure.persistence;

import com.sa.elecciones.elections.application.model.SeatReservationData;
import com.sa.elecciones.elections.domain.ElectoralTable;
import com.sa.elecciones.elections.features.reserveseat.application.port.out.ISeatReservationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class SeatReservationPersistenceAdapter implements ISeatReservationRepository {
  private final SeatReservationRepository reservations;
  private final ElectoralTableRepository tables;
  private final EntityManager entityManager;

  public SeatReservationPersistenceAdapter(
      SeatReservationRepository reservations,
      ElectoralTableRepository tables,
      EntityManager entityManager) {
    this.reservations = reservations;
    this.tables = tables;
    this.entityManager = entityManager;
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
  public ElectoralTable findTableForUpdate(Long electoralTableId) {
    ElectoralTableEntity entity = findTable(electoralTableId);
    // refresh vuelve a leer la fila: la que ya está en memoria puede tener lugares desactualizados.
    entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE);
    return new ElectoralTable(entity.getId(), entity.getCapacity());
  }

  @Override
  public void saveAvailableSeats(ElectoralTable table) {
    ElectoralTableEntity entity = findTable(table.getId());
    entity.setCapacity(table.getAvailableSeats());
    tables.save(entity);
  }

  private ElectoralTableEntity findTable(Long electoralTableId) {
    return tables.findById(electoralTableId)
        .orElseThrow(() -> new IllegalStateException("Electoral table not found"));
  }
}

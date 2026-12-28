package com.sa.elecciones.elections.features.reserveseat.application;

import com.sa.elecciones.elections.application.api.IElection;
import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import com.sa.elecciones.elections.application.model.SeatReservationData;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.domain.ElectoralTable;
import com.sa.elecciones.elections.domain.SeatReservationState;
import com.sa.elecciones.elections.features.reserveseat.application.port.out.ISeatReservationRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Paso 3 de la SAGA de empadronamiento y su compensación. Ambas operaciones se pueden repetir. */
@Service
public class ReserveSeatUseCase {
  private final IElection elections;
  private final ISeatReservationRepository reservations;

  public ReserveSeatUseCase(IElection elections, ISeatReservationRepository reservations) {
    this.elections = elections;
    this.reservations = reservations;
  }

  @Transactional
  public ReserveSeatResult reserve(ReserveSeatCommand command) {
    reservations.lockSaga(command.sagaId());
    Optional<SeatReservationData> previous = reservations.findBySagaId(command.sagaId());
    if (previous.isPresent()) {
      return repeat(previous.get(), command);
    }

    ElectionData election = elections.findElectionById(command.electionId())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"));
    if (election.state() != ElectionState.PROGRAMADA) {
      throw new ElectionConflictException("Seats can only be reserved during PROGRAMADA");
    }

    for (ElectoralTableData table : elections.findTablesByElectionIdAndMunicipalityCode(
        command.electionId(), command.municipalityCode())) {
      // La mesa pudo llenarse después de la consulta; en ese caso se prueba la siguiente.
      if (takeSeat(table.id())) {
        reservations.save(new SeatReservationData(
            command.sagaId(), table.id(), SeatReservationState.RESERVADA));
        return new ReserveSeatResult(command.sagaId(), table);
      }
    }
    throw new ElectionConflictException("No electoral table with available seats in the municipality");
  }

  @Transactional
  public void release(UUID sagaId) {
    reservations.lockSaga(sagaId);
    Optional<SeatReservationData> previous = reservations.findBySagaId(sagaId);
    if (previous.isPresent() && previous.get().state() == SeatReservationState.LIBERADA) {
      return;
    }

    // Sin reserva previa también se guarda LIBERADA, para rechazar una reserva que llegue tarde.
    Long tableId = previous.map(SeatReservationData::electoralTableId).orElse(null);
    reservations.save(new SeatReservationData(sagaId, tableId, SeatReservationState.LIBERADA));
    if (tableId != null) {
      returnSeat(tableId);
    }
  }

  private boolean takeSeat(Long tableId) {
    ElectoralTable table = reservations.findTableForUpdate(tableId);
    if (!table.hasAvailableSeats()) {
      return false;
    }
    table.reserveSeat();
    reservations.saveAvailableSeats(table);
    return true;
  }

  private void returnSeat(Long tableId) {
    ElectoralTable table = reservations.findTableForUpdate(tableId);
    table.releaseSeat();
    reservations.saveAvailableSeats(table);
  }

  private ReserveSeatResult repeat(SeatReservationData reservation, ReserveSeatCommand command) {
    if (reservation.state() == SeatReservationState.LIBERADA) {
      throw new ElectionConflictException("The seat reservation was already released");
    }
    ElectoralTableData table = elections.findTableById(reservation.electoralTableId())
        .orElseThrow(() -> new ElectionNotFoundException("Electoral table not found"));
    PollingStationData station = elections.findStationById(table.pollingStationId())
        .orElseThrow(() -> new ElectionNotFoundException("Polling station not found"));
    if (!station.electionId().equals(command.electionId())
        || !station.municipalityCode().equals(command.municipalityCode())) {
      throw new ElectionConflictException("The saga already reserved a seat with different data");
    }
    return new ReserveSeatResult(reservation.sagaId(), table);
  }
}

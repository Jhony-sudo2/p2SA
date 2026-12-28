package com.sa.elecciones.elections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sa.elecciones.elections.application.api.IElection;
import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.application.model.SeatReservationData;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.domain.ElectoralTable;
import com.sa.elecciones.elections.domain.SeatReservationState;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatCommand;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatUseCase;
import com.sa.elecciones.elections.features.reserveseat.application.port.out.ISeatReservationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class ReserveSeatUseCaseTest {
  private static final UUID SAGA = UUID.randomUUID();
  private static final ReserveSeatCommand COMMAND = new ReserveSeatCommand(SAGA, 1L, "0101");

  private final IElection elections = mock(IElection.class);
  private final ISeatReservationRepository reservations = mock(ISeatReservationRepository.class);
  private final ReserveSeatUseCase useCase = new ReserveSeatUseCase(elections, reservations);

  @Test
  void reservesTheNextTableWhenTheFirstOneFillsUp() {
    ElectoralTableData full = ElectionTestFixtures.table();
    ElectoralTableData free = new ElectoralTableData(41L, 30L, "CENTRO-01", "MESA-02", 1, null, null);
    givenElection(ElectionState.PROGRAMADA);
    when(elections.findTablesByElectionIdAndMunicipalityCode(1L, "0101"))
        .thenReturn(List.of(full, free));
    when(reservations.findTableForUpdate(40L)).thenReturn(new ElectoralTable(40L, 0));
    ElectoralTable lastSeat = new ElectoralTable(41L, 1);
    when(reservations.findTableForUpdate(41L)).thenReturn(lastSeat);

    assertEquals(free, useCase.reserve(COMMAND).table());

    assertEquals(0, lastSeat.getAvailableSeats());
    verify(reservations).saveAvailableSeats(lastSeat);
    InOrder order = inOrder(reservations);
    order.verify(reservations).lockSaga(SAGA);
    order.verify(reservations).findBySagaId(SAGA);
    order.verify(reservations).save(reservation(41L, SeatReservationState.RESERVADA));
  }

  @Test
  void rejectsWhenNoTableHasSeats() {
    givenElection(ElectionState.PROGRAMADA);
    when(elections.findTablesByElectionIdAndMunicipalityCode(1L, "0101"))
        .thenReturn(List.of(ElectionTestFixtures.table()));
    when(reservations.findTableForUpdate(40L)).thenReturn(new ElectoralTable(40L, 0));

    assertThrows(ElectionConflictException.class, () -> useCase.reserve(COMMAND));
    verify(reservations, never()).save(any());
  }

  @Test
  void rejectsElectionsThatAreMissingOrNotScheduled() {
    assertThrows(ElectionNotFoundException.class, () -> useCase.reserve(COMMAND));
    givenElection(ElectionState.ABIERTA);
    assertThrows(ElectionConflictException.class, () -> useCase.reserve(COMMAND));
    verify(reservations, never()).saveAvailableSeats(any());
  }

  @Test
  void repeatedReservationReturnsTheSameTableWithoutTakingAnotherSeat() {
    givenReservation(40L, SeatReservationState.RESERVADA);
    when(elections.findTableById(40L)).thenReturn(Optional.of(ElectionTestFixtures.table()));
    when(elections.findStationById(30L)).thenReturn(Optional.of(ElectionTestFixtures.station()));

    assertEquals(40L, useCase.reserve(COMMAND).table().id());
    assertThrows(ElectionConflictException.class,
        () -> useCase.reserve(new ReserveSeatCommand(SAGA, 2L, "0101")));
    assertThrows(ElectionConflictException.class,
        () -> useCase.reserve(new ReserveSeatCommand(SAGA, 1L, "0201")));
    verify(reservations, never()).saveAvailableSeats(any());
  }

  @Test
  void rejectsAReservationThatArrivesAfterItsRelease() {
    givenReservation(null, SeatReservationState.LIBERADA);

    assertThrows(ElectionConflictException.class, () -> useCase.reserve(COMMAND));
    verify(reservations, never()).saveAvailableSeats(any());
  }

  @Test
  void releaseReturnsTheReservedSeat() {
    givenReservation(40L, SeatReservationState.RESERVADA);
    ElectoralTable table = new ElectoralTable(40L, 0);
    when(reservations.findTableForUpdate(40L)).thenReturn(table);

    useCase.release(SAGA);

    verify(reservations).save(reservation(40L, SeatReservationState.LIBERADA));
    assertEquals(1, table.getAvailableSeats());
    verify(reservations).saveAvailableSeats(table);
  }

  @Test
  void repeatedReleaseDoesNothing() {
    givenReservation(40L, SeatReservationState.LIBERADA);

    useCase.release(SAGA);

    verify(reservations, never()).save(any());
    verify(reservations, never()).saveAvailableSeats(any());
  }

  @Test
  void releaseWithoutReservationIsRememberedAndReturnsNoSeat() {
    useCase.release(SAGA);

    verify(reservations).save(reservation(null, SeatReservationState.LIBERADA));
    verify(reservations, never()).saveAvailableSeats(any());
  }

  private void givenElection(ElectionState state) {
    when(elections.findElectionById(1L)).thenReturn(Optional.of(ElectionTestFixtures.election(state)));
  }

  private void givenReservation(Long tableId, SeatReservationState state) {
    when(reservations.findBySagaId(SAGA)).thenReturn(Optional.of(reservation(tableId, state)));
  }

  private static SeatReservationData reservation(Long tableId, SeatReservationState state) {
    return new SeatReservationData(SAGA, tableId, state);
  }
}

package com.sa.elecciones.elections.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ElectoralTableTest {
  @Test
  void reservingTakesOneSeatAndReleasingReturnsIt() {
    ElectoralTable table = new ElectoralTable(40L, 2);

    table.reserveSeat();
    assertEquals(1, table.getAvailableSeats());

    table.releaseSeat();
    assertEquals(2, table.getAvailableSeats());
  }

  @Test
  void aFullTableAcceptsNoMoreReservations() {
    ElectoralTable table = new ElectoralTable(40L, 1);
    table.reserveSeat();

    assertFalse(table.hasAvailableSeats());
    assertThrows(ElectionRuleException.class, table::reserveSeat);
    assertEquals(0, table.getAvailableSeats());
  }
}

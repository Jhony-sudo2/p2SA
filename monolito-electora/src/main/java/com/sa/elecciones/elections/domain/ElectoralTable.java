package com.sa.elecciones.elections.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ElectoralTable {
  private final Long id;
  private int availableSeats;

  public boolean hasAvailableSeats() {
    return availableSeats > 0;
  }

  public void reserveSeat() {
    if (!hasAvailableSeats()) {
      throw new ElectionRuleException("The electoral table has no available seats");
    }
    availableSeats--;
  }

  public void releaseSeat() {
    availableSeats++;
  }
}

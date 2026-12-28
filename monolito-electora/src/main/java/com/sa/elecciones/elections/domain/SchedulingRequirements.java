package com.sa.elecciones.elections.domain;

import java.util.List;

/** Lo que ya tiene la elección al momento de programarla. */
public record SchedulingRequirements(
    boolean hasApprovedPresidency,
    boolean hasPollingStation,
    boolean everyStationHasTable,
    List<String> municipalitiesWithoutMayor) {
  public SchedulingRequirements {
    municipalitiesWithoutMayor = List.copyOf(municipalitiesWithoutMayor);
  }
}

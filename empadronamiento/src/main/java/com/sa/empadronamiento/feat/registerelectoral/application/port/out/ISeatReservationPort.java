package com.sa.empadronamiento.feat.registerelectoral.application.port.out;

import com.sa.empadronamiento.feat.registerelectoral.application.SeatData;
import java.util.Optional;
import java.util.UUID;

public interface ISeatReservationPort {
  /** Vacío si el monolito respondió que no hay lugar; en ese caso no reservó nada. */
  Optional<SeatData> reserve(UUID sagaId, Long electionId, String municipalityCode);
}

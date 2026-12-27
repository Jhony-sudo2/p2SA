package com.sa.elecciones.elections.application.port.out;

import java.util.UUID;

public interface IProcessedEventRepository {
  /**
   * Registra el evento como procesado, en la misma transacción que sus efectos.
   *
   * @return false si ya se había procesado.
   */
  boolean registerIfNew(UUID eventId);
}

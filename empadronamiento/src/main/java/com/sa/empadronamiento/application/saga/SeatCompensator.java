package com.sa.empadronamiento.application.saga;

import com.sa.empadronamiento.application.port.out.ISeatReleasePort;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Compensación de la SAGA: libera el lugar en el monolito. No abre transacciones durante el HTTP. */
@Component
public class SeatCompensator {
  private static final Logger LOGGER = LoggerFactory.getLogger(SeatCompensator.class);

  private final ISeatReleasePort seats;
  private final RegistrationSagaService sagas;

  public SeatCompensator(ISeatReleasePort seats, RegistrationSagaService sagas) {
    this.seats = seats;
    this.sagas = sagas;
  }

  /** Si no lo logra, la SAGA sigue en COMPENSANDO y la recuperación lo vuelve a intentar. */
  public void compensate(UUID sagaId) {
    try {
      seats.release(sagaId);
    } catch (RuntimeException exception) {
      LOGGER.warn("Compensation pending saga={} cause={}",
          sagaId, exception.getClass().getSimpleName());
      sagas.releaseFailed(sagaId);
      return;
    }
    sagas.seatReleased(sagaId);
  }
}

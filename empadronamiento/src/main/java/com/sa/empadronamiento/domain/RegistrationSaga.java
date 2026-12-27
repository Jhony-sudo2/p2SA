package com.sa.empadronamiento.domain;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Estado de una ejecución de la SAGA de empadronamiento y sus cambios permitidos. */
@Getter
@AllArgsConstructor
public class RegistrationSaga {
  private final UUID id;
  private final Long electionId;
  private final Long userId;
  private SagaState state;
  private boolean seatRequested;
  private Long electoralTableId;
  private String failureReason;
  private int releaseAttempts;
  private final OffsetDateTime createdAt;
  private final OffsetDateTime updatedAt;

  public static RegistrationSaga start(Long electionId, Long userId) {
    return new RegistrationSaga(UUID.randomUUID(), electionId, userId, SagaState.INICIADA,
        false, null, null, 0, null, null);
  }

  /** Se marca antes de llamar al monolito, porque puede reservar y no llegar a responder. */
  public void requestSeat() {
    requireActive();
    seatRequested = true;
  }

  public void seatReserved(Long tableId) {
    requireActive();
    electoralTableId = tableId;
  }

  /** El monolito respondió que no reservó: no queda nada que liberar. */
  public void seatRejected() {
    requireActive();
    seatRequested = false;
  }

  public void complete() {
    requireActive();
    state = SagaState.COMPLETADA;
  }

  /** @return false si la SAGA ya no estaba en curso; en ese caso no cambia. */
  public boolean fail(String reason) {
    if (state != SagaState.INICIADA) {
      return false;
    }
    state = seatRequested ? SagaState.COMPENSANDO : SagaState.FALLIDA;
    failureReason = reason;
    return true;
  }

  /** @return false si no había una compensación pendiente. */
  public boolean seatReleased() {
    if (state != SagaState.COMPENSANDO) {
      return false;
    }
    releaseAttempts++;
    state = SagaState.COMPENSADA;
    return true;
  }

  public void releaseFailed() {
    if (state == SagaState.COMPENSANDO) {
      releaseAttempts++;
    }
  }

  private void requireActive() {
    if (state != SagaState.INICIADA) {
      throw new SagaNotActiveException();
    }
  }
}

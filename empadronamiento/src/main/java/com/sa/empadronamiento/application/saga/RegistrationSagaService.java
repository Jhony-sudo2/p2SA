package com.sa.empadronamiento.application.saga;

import com.sa.empadronamiento.application.exception.EmpadronamientoNotFoundException;
import com.sa.empadronamiento.application.port.out.IRegistrationSagaRepository;
import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.domain.SagaStepResult;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Guarda cada avance de la SAGA en su propia transacción, para que sobreviva a una caída. */
@Service
public class RegistrationSagaService {
  private final IRegistrationSagaRepository sagas;

  public RegistrationSagaService(IRegistrationSagaRepository sagas) {
    this.sagas = sagas;
  }

  @Transactional
  public UUID start(Long electionId, Long userId) {
    RegistrationSaga saga = RegistrationSaga.start(electionId, userId);
    sagas.create(saga);
    return saga.getId();
  }

  @Transactional
  public void stepCompleted(UUID sagaId, SagaStep step) {
    sagas.addStep(sagaId, step, SagaStepResult.COMPLETADO, null);
  }

  @Transactional
  public void requestSeat(UUID sagaId) {
    change(sagaId, RegistrationSaga::requestSeat);
    sagas.addStep(sagaId, SagaStep.RESERVAR_LUGAR, SagaStepResult.INICIADO, null);
  }

  @Transactional
  public void seatReserved(UUID sagaId, Long tableId) {
    change(sagaId, saga -> saga.seatReserved(tableId));
    sagas.addStep(sagaId, SagaStep.RESERVAR_LUGAR, SagaStepResult.COMPLETADO, null);
  }

  @Transactional
  public void seatRejected(UUID sagaId) {
    change(sagaId, RegistrationSaga::seatRejected);
  }

  /** Debe llamarse dentro de la transacción que guarda el padrón. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void complete(UUID sagaId) {
    change(sagaId, RegistrationSaga::complete);
    sagas.addStep(sagaId, SagaStep.REGISTRAR_PADRON, SagaStepResult.COMPLETADO, null);
    sagas.addStep(sagaId, SagaStep.CONFIRMAR, SagaStepResult.COMPLETADO, null);
  }

  /** @return el estado en que queda; una SAGA que ya no estaba en curso no cambia. */
  @Transactional
  public SagaState fail(UUID sagaId, SagaStep step, String reason) {
    RegistrationSaga saga = load(sagaId);
    if (saga.fail(reason)) {
      sagas.update(saga);
      sagas.addStep(sagaId, step, SagaStepResult.FALLIDO, reason);
      if (saga.getState() == SagaState.COMPENSANDO) {
        sagas.addStep(sagaId, SagaStep.LIBERAR_LUGAR, SagaStepResult.INICIADO, null);
      }
    }
    return saga.getState();
  }

  @Transactional
  public void seatReleased(UUID sagaId) {
    RegistrationSaga saga = load(sagaId);
    if (saga.seatReleased()) {
      sagas.update(saga);
      sagas.addStep(sagaId, SagaStep.LIBERAR_LUGAR, SagaStepResult.COMPLETADO, null);
    }
  }

  @Transactional
  public void releaseFailed(UUID sagaId) {
    change(sagaId, RegistrationSaga::releaseFailed);
  }

  private void change(UUID sagaId, Consumer<RegistrationSaga> transition) {
    RegistrationSaga saga = load(sagaId);
    transition.accept(saga);
    sagas.update(saga);
  }

  private RegistrationSaga load(UUID sagaId) {
    return sagas.findByIdForUpdate(sagaId)
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Registration saga not found"));
  }
}

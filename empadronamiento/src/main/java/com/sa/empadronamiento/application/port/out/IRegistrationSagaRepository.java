package com.sa.empadronamiento.application.port.out;

import com.sa.empadronamiento.application.exception.RegistrationInProgressException;
import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.domain.SagaStepResult;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IRegistrationSagaRepository {
  /** @throws RegistrationInProgressException si el ciudadano ya tiene una solicitud en curso. */
  void create(RegistrationSaga saga);

  /** Bloquea la SAGA hasta el fin de la transacción. */
  Optional<RegistrationSaga> findByIdForUpdate(UUID sagaId);

  void update(RegistrationSaga saga);

  void addStep(UUID sagaId, SagaStep step, SagaStepResult result, String detail);

  List<UUID> findIds(SagaState state, OffsetDateTime updatedBefore, int limit);
}

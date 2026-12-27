package com.sa.empadronamiento.feat.consultsaga.application.port.out;

import com.sa.empadronamiento.application.model.SagaStepData;
import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.feat.consultsaga.application.SagaPage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ISagaQueryRepository {
  List<RegistrationSaga> findByElectionAndUser(Long electionId, Long userId);

  /** Los filtros nulos no se aplican. */
  SagaPage search(Long electionId, SagaState state, int page, int size);

  Optional<RegistrationSaga> findById(UUID sagaId);

  List<SagaStepData> findSteps(UUID sagaId);
}

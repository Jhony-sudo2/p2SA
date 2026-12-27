package com.sa.empadronamiento.feat.recoversagas.application;

import com.sa.empadronamiento.application.port.out.IRegistrationSagaRepository;
import com.sa.empadronamiento.application.saga.RegistrationSagaService;
import com.sa.empadronamiento.application.saga.SeatCompensator;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.domain.SagaStep;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Retoma lo que quedó a medias: SAGAS sin terminar y lugares que no se pudieron liberar. */
@Service
public class RecoverSagasUseCase {
  private static final Logger LOGGER = LoggerFactory.getLogger(RecoverSagasUseCase.class);
  private static final int BATCH = 50;

  private final IRegistrationSagaRepository repository;
  private final RegistrationSagaService sagas;
  private final SeatCompensator compensator;
  private final Duration staleAfter;

  public RecoverSagasUseCase(
      IRegistrationSagaRepository repository,
      RegistrationSagaService sagas,
      SeatCompensator compensator,
      @Value("${saga.stale-after:2m}") Duration staleAfter) {
    this.repository = repository;
    this.sagas = sagas;
    this.compensator = compensator;
    this.staleAfter = staleAfter;
  }

  public void execute() {
    OffsetDateTime now = OffsetDateTime.now();
    for (UUID sagaId : repository.findIds(SagaState.INICIADA, now.minus(staleAfter), BATCH)) {
      attempt(sagaId, () -> sagas.fail(
          sagaId, SagaStep.RECUPERAR, "La solicitud no terminó a tiempo."));
    }
    for (UUID sagaId : repository.findIds(SagaState.COMPENSANDO, now, BATCH)) {
      attempt(sagaId, () -> compensator.compensate(sagaId));
    }
  }

  private void attempt(UUID sagaId, Runnable action) {
    try {
      action.run();
    } catch (RuntimeException exception) {
      LOGGER.error("Saga recovery failed saga={}", sagaId, exception);
    }
  }
}

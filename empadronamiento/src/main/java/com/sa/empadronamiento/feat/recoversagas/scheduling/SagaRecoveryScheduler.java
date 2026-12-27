package com.sa.empadronamiento.feat.recoversagas.scheduling;

import com.sa.empadronamiento.feat.recoversagas.application.RecoverSagasUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SagaRecoveryScheduler {
  private final RecoverSagasUseCase useCase;

  public SagaRecoveryScheduler(RecoverSagasUseCase useCase) {
    this.useCase = useCase;
  }

  @Scheduled(
      initialDelayString = "${saga.recovery-delay:10s}",
      fixedDelayString = "${saga.recovery-delay:10s}")
  public void recover() {
    useCase.execute();
  }
}

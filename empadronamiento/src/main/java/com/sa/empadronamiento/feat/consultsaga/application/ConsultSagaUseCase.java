package com.sa.empadronamiento.feat.consultsaga.application;

import com.sa.empadronamiento.application.exception.EmpadronamientoNotFoundException;
import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.feat.consultsaga.application.port.out.ISagaQueryRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultSagaUseCase {
  private static final int MAX_SIZE = 100;

  private final ISagaQueryRepository repository;

  public ConsultSagaUseCase(ISagaQueryRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<RegistrationSaga> findOwn(Long electionId, Long userId) {
    return repository.findByElectionAndUser(electionId, userId);
  }

  @Transactional(readOnly = true)
  public SagaPage search(Long electionId, SagaState state, int page, int size) {
    return repository.search(
        electionId, state, Math.max(page, 0), Math.min(Math.max(size, 1), MAX_SIZE));
  }

  @Transactional(readOnly = true)
  public SagaDetail findDetail(UUID sagaId) {
    RegistrationSaga saga = repository.findById(sagaId)
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Registration saga not found"));
    return new SagaDetail(saga, repository.findSteps(sagaId));
  }
}

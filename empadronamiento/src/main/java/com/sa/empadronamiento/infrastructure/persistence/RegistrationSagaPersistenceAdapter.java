package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.application.exception.RegistrationInProgressException;
import com.sa.empadronamiento.application.model.SagaStepData;
import com.sa.empadronamiento.application.port.out.IRegistrationSagaRepository;
import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.domain.SagaStepResult;
import com.sa.empadronamiento.feat.consultsaga.application.SagaPage;
import com.sa.empadronamiento.feat.consultsaga.application.port.out.ISagaQueryRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class RegistrationSagaPersistenceAdapter
    implements IRegistrationSagaRepository, ISagaQueryRepository {
  private final RegistrationSagaJpaRepository sagas;
  private final RegistrationSagaStepJpaRepository steps;

  public RegistrationSagaPersistenceAdapter(
      RegistrationSagaJpaRepository sagas, RegistrationSagaStepJpaRepository steps) {
    this.sagas = sagas;
    this.steps = steps;
  }

  @Override
  @Transactional
  public void create(RegistrationSaga saga) {
    RegistrationSagaJpaEntity entity = new RegistrationSagaJpaEntity();
    entity.setId(saga.getId());
    entity.setElectionId(saga.getElectionId());
    entity.setUserId(saga.getUserId());
    entity.setCreatedAt(OffsetDateTime.now());
    copy(saga, entity);
    try {
      sagas.saveAndFlush(entity);
    } catch (DataIntegrityViolationException exception) {
      if (Constraints.violated(exception, "uq_registration_saga_in_progress")) {
        throw new RegistrationInProgressException();
      }
      throw exception;
    }
  }

  @Override
  @Transactional
  public Optional<RegistrationSaga> findByIdForUpdate(UUID sagaId) {
    return sagas.findByIdForUpdate(sagaId).map(this::toDomain);
  }

  @Override
  @Transactional
  public void update(RegistrationSaga saga) {
    copy(saga, sagas.findById(saga.getId()).orElseThrow());
  }

  @Override
  @Transactional
  public void addStep(UUID sagaId, SagaStep step, SagaStepResult result, String detail) {
    RegistrationSagaStepJpaEntity entity = new RegistrationSagaStepJpaEntity();
    entity.setSagaId(sagaId);
    entity.setStep(step);
    entity.setResult(result);
    entity.setDetail(detail);
    entity.setOccurredAt(OffsetDateTime.now());
    steps.save(entity);
  }

  @Override
  @Transactional(readOnly = true)
  public List<UUID> findIds(SagaState state, OffsetDateTime updatedBefore, int limit) {
    return sagas.findIds(state, updatedBefore, Limit.of(limit));
  }

  @Override
  public List<RegistrationSaga> findByElectionAndUser(Long electionId, Long userId) {
    return sagas.findByElectionIdAndUserIdOrderByCreatedAtDesc(electionId, userId).stream()
        .map(this::toDomain).toList();
  }

  @Override
  public SagaPage search(Long electionId, SagaState state, int page, int size) {
    RegistrationSagaJpaEntity filter = new RegistrationSagaJpaEntity();
    filter.setElectionId(electionId);
    filter.setState(state);
    Page<RegistrationSagaJpaEntity> result = sagas.findAll(
        Example.of(filter, ExampleMatcher.matching().withIgnorePaths("seatRequested", "releaseAttempts")),
        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    return new SagaPage(
        result.getContent().stream().map(this::toDomain).toList(), result.getTotalElements());
  }

  @Override
  public Optional<RegistrationSaga> findById(UUID sagaId) {
    return sagas.findById(sagaId).map(this::toDomain);
  }

  @Override
  public List<SagaStepData> findSteps(UUID sagaId) {
    return steps.findBySagaIdOrderByIdAsc(sagaId).stream()
        .map(step -> new SagaStepData(
            step.getStep(), step.getResult(), step.getDetail(), step.getOccurredAt()))
        .toList();
  }

  private void copy(RegistrationSaga saga, RegistrationSagaJpaEntity entity) {
    entity.setState(saga.getState());
    entity.setSeatRequested(saga.isSeatRequested());
    entity.setElectoralTableId(saga.getElectoralTableId());
    entity.setFailureReason(saga.getFailureReason());
    entity.setReleaseAttempts(saga.getReleaseAttempts());
    entity.setUpdatedAt(OffsetDateTime.now());
  }

  private RegistrationSaga toDomain(RegistrationSagaJpaEntity entity) {
    return new RegistrationSaga(entity.getId(), entity.getElectionId(), entity.getUserId(),
        entity.getState(), entity.isSeatRequested(), entity.getElectoralTableId(),
        entity.getFailureReason(), entity.getReleaseAttempts(), entity.getCreatedAt(),
        entity.getUpdatedAt());
  }
}

package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.port.out.IElectionQueryRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ElectionPersistenceAdapter implements IElectionQueryRepository {
  private final ElectionJpaRepository elections;

  public ElectionPersistenceAdapter(ElectionJpaRepository elections) {
    this.elections = elections;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<ElectionData> findElectionById(Long electionId) {
    return elections.findById(electionId).map(this::toData);
  }

  private ElectionData toData(ElectionJpaEntity entity) {
    return new ElectionData(
        entity.getId(), entity.getCode(), entity.getName(),
        entity.getVoterRegistrationDeadline(), entity.getStartDate(), entity.getState());
  }
}

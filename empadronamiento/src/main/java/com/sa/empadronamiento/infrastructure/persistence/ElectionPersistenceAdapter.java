package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.port.out.IElectionQueryRepository;
import com.sa.empadronamiento.feat.scheduleelection.application.port.out.IScheduleElectionRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ElectionPersistenceAdapter
    implements IElectionQueryRepository, IScheduleElectionRepository {
  private final ElectionJpaRepository elections;

  public ElectionPersistenceAdapter(ElectionJpaRepository elections) {
    this.elections = elections;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<ElectionData> findElectionById(Long electionId) {
    return elections.findById(electionId).map(this::toData);
  }

  @Override
  @Transactional
  public void saveScheduledElection(ElectionData election) {
    ElectionJpaEntity entity = new ElectionJpaEntity();
    entity.setId(election.id());
    entity.setCode(election.code());
    entity.setName(election.name());
    entity.setVoterRegistrationDeadline(election.voterRegistrationDeadline());
    entity.setStartDate(election.startDate());
    entity.setState(election.state());
    elections.save(entity);
  }

  private ElectionData toData(ElectionJpaEntity entity) {
    return new ElectionData(
        entity.getId(), entity.getCode(), entity.getName(),
        entity.getVoterRegistrationDeadline(), entity.getStartDate(), entity.getState());
  }
}

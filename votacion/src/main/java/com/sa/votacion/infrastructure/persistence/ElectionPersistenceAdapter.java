package com.sa.votacion.infrastructure.persistence;

import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionStateRepository;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.feat.scheduleelection.application.port.out.IScheduleElectionRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ElectionPersistenceAdapter implements IElectionQueryRepository, IElectionStateRepository,
    IScheduleElectionRepository {
  private final ElectionJpaRepository elections;
  private final ElectionCandidacyJpaRepository candidacies;

  public ElectionPersistenceAdapter(
      ElectionJpaRepository elections, ElectionCandidacyJpaRepository candidacies) {
    this.elections = elections;
    this.candidacies = candidacies;
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<ElectionData> findElectionById(Long electionId) {
    return elections.findById(electionId).map(this::toData);
  }

  // MANDATORY: sin la transacción del caso de uso, el bloqueo se soltaría al retornar.
  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<ElectionData> findElectionByIdForUpdate(Long electionId) {
    return elections.findByIdForUpdate(electionId).map(this::toData);
  }

  @Override
  @Transactional(readOnly = true)
  public List<CandidacyData> findApprovedCandidaciesByElectionId(Long electionId) {
    return candidacies.findByElectionIdOrderById(electionId).stream().map(this::toData).toList();
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void changeState(Long electionId, ElectionState state) {
    ElectionJpaEntity entity = elections.findById(electionId)
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    entity.setState(state);
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void saveScheduledElection(ElectionData election, List<CandidacyData> ballot) {
    ElectionJpaEntity entity = new ElectionJpaEntity();
    entity.setId(election.id());
    entity.setCode(election.code());
    entity.setName(election.name());
    entity.setStartDate(election.startDate());
    entity.setEndDate(election.endDate());
    entity.setState(election.state());
    elections.saveAndFlush(entity);
    candidacies.saveAll(ballot.stream().map(this::toEntity).toList());
  }

  private ElectionCandidacyJpaEntity toEntity(CandidacyData candidacy) {
    ElectionCandidacyJpaEntity entity = new ElectionCandidacyJpaEntity();
    entity.setId(candidacy.id());
    entity.setElectionId(candidacy.electionId());
    entity.setPartyCode(candidacy.partyCode());
    entity.setCandidateCui(candidacy.candidateCui());
    entity.setPublicOffice(candidacy.publicOffice());
    entity.setMunicipalityCode(candidacy.municipalityCode());
    entity.setDepartmentCode(candidacy.departmentCode());
    entity.setPhotoFileId(candidacy.photoFileId());
    return entity;
  }

  private ElectionData toData(ElectionJpaEntity entity) {
    return new ElectionData(
        entity.getId(), entity.getCode(), entity.getName(),
        entity.getStartDate(), entity.getEndDate(), entity.getState());
  }

  private CandidacyData toData(ElectionCandidacyJpaEntity entity) {
    return new CandidacyData(
        entity.getId(), entity.getElectionId(), entity.getPartyCode(), entity.getCandidateCui(),
        entity.getPublicOffice(), entity.getMunicipalityCode(), entity.getDepartmentCode(),
        entity.getPhotoFileId());
  }
}

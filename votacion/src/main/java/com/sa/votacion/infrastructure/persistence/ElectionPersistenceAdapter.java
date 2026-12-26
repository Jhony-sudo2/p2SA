package com.sa.votacion.infrastructure.persistence;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ElectionPersistenceAdapter implements IElectionQueryRepository {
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

  private ElectionData toData(ElectionJpaEntity entity) {
    return new ElectionData(
        entity.getId(), entity.getCode(), entity.getName(),
        entity.getStartDate(), entity.getEndDate(), entity.getState());
  }

  private CandidacyData toData(ElectionCandidacyJpaEntity entity) {
    return new CandidacyData(
        entity.getId(), entity.getElectionId(), entity.getPartyCode(), entity.getCandidateCui(),
        entity.getPublicOffice(), entity.getMunicipalityCode(), entity.getPhotoFileId());
  }
}

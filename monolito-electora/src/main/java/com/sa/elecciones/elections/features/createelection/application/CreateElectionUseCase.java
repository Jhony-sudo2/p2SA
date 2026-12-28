package com.sa.elecciones.elections.features.createelection.application;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.domain.Election;
import com.sa.elecciones.elections.features.createelection.application.port.out.ICreateElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateElectionUseCase {
  private final IElectionRepository electionRepository;
  private final ICreateElectionRepository createElectionRepository;

  public CreateElectionUseCase(
      IElectionRepository electionRepository, ICreateElectionRepository createElectionRepository) {
    this.electionRepository = electionRepository;
    this.createElectionRepository = createElectionRepository;
  }

  @Transactional
  public CreateElectionResult execute(CreateElectionCommand command) {
    Election election = Election.create(command.code(), command.name(),
        command.partyRegistrationDeadline(), command.candidacyRegistrationDeadline(),
        command.voterRegistrationDeadline(), command.startDate(), command.endDate(),
        command.evaluationDate());
    if (createElectionRepository.existsElectionByCode(election.getCode())) {
      throw new ElectionConflictException("Election code already exists");
    }
    if (createElectionRepository.existsUnpublishedElection()) {
      throw new ElectionConflictException("An unpublished election already exists");
    }
    return new CreateElectionResult(electionRepository.saveElection(ElectionData.from(election)));
  }
}

package com.sa.elecciones.elections.features.publishelection.application;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.ElectionChangeData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.port.out.IElectionChangeRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.application.port.out.IProcessedEventRepository;
import com.sa.elecciones.elections.domain.ElectionState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lleva la elección a PUBLICADA cuando el servicio de votación publica los resultados definitivos. */
@Service
public class PublishElectionUseCase {
  private static final Logger LOGGER = LoggerFactory.getLogger(PublishElectionUseCase.class);

  private final IElectionRepository electionRepository;
  private final IElectionChangeRepository electionChangeRepository;
  private final IProcessedEventRepository processedEventRepository;

  public PublishElectionUseCase(IElectionRepository electionRepository,
      IElectionChangeRepository electionChangeRepository,
      IProcessedEventRepository processedEventRepository) {
    this.electionRepository = electionRepository;
    this.electionChangeRepository = electionChangeRepository;
    this.processedEventRepository = processedEventRepository;
  }

  @Transactional
  public void execute(PublishElectionCommand command) {
    if (!processedEventRepository.registerIfNew(command.eventId())) {
      LOGGER.info("Duplicate event ignored event={}", command.eventId());
      return;
    }
    ElectionData current = electionRepository.findElectionByIdForUpdate(command.electionId())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"));
    if (current.state() != ElectionState.CERRADA) {
      throw new ElectionConflictException("Only a closed election can become PUBLICADA");
    }
    electionRepository.saveElection(new ElectionData(current.id(), current.code(), current.name(),
        current.partyRegistrationDeadline(), current.candidacyRegistrationDeadline(),
        current.voterRegistrationDeadline(), current.startDate(), current.endDate(),
        current.createdAt(), command.publicationDate(), ElectionState.PUBLICADA));
    electionChangeRepository.saveElectionChange(new ElectionChangeData(null, current.id(),
        current.state(), ElectionState.PUBLICADA, command.publishedByUserId(),
        command.publicationDate()));
  }
}

package com.sa.elecciones.elections.features.publishelection.application;

import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.ElectionChangeData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.port.out.IElectionChangeRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.application.port.out.IProcessedEventRepository;
import com.sa.elecciones.elections.domain.Election;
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
    Election election = electionRepository.findElectionByIdForUpdate(command.electionId())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"))
        .toDomain();
    ElectionState previousState = election.getState();
    election.publish(command.publicationDate());

    electionRepository.saveElection(ElectionData.from(election));
    electionChangeRepository.saveElectionChange(new ElectionChangeData(null, election.getId(),
        previousState, election.getState(), command.publishedByUserId(),
        command.publicationDate()));
  }
}

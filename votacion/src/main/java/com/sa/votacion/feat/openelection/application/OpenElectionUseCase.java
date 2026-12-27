package com.sa.votacion.feat.openelection.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionStateRepository;
import com.sa.votacion.application.port.out.IProcessedEventRepository;
import com.sa.votacion.domain.ElectionState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Habilita la recepción de papeletas en la copia local de la elección. */
@Service
public class OpenElectionUseCase {
  private static final Logger LOGGER = LoggerFactory.getLogger(OpenElectionUseCase.class);

  private final IElectionQueryRepository electionRepository;
  private final IElectionStateRepository stateRepository;
  private final IProcessedEventRepository processedEventRepository;

  public OpenElectionUseCase(
      IElectionQueryRepository electionRepository,
      IElectionStateRepository stateRepository,
      IProcessedEventRepository processedEventRepository) {
    this.electionRepository = electionRepository;
    this.stateRepository = stateRepository;
    this.processedEventRepository = processedEventRepository;
  }

  @Transactional
  public void execute(OpenElectionCommand command) {
    if (!processedEventRepository.registerIfNew(command.eventId())) {
      LOGGER.info("Duplicate event ignored event={}", command.eventId());
      return;
    }
    // Cada evento llega por su cola: si este se adelanta a EleccionProgramada, el error hace que se reintente.
    ElectionData election = electionRepository.findElectionByIdForUpdate(command.electionId())
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    if (election.state() != ElectionState.PROGRAMADA) {
      throw new VotacionesConflictException("Only a scheduled election can be opened");
    }
    stateRepository.changeState(election.id(), ElectionState.ABIERTA);
  }
}

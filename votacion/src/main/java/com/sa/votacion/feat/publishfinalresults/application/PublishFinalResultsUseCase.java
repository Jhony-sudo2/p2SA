package com.sa.votacion.feat.publishfinalresults.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.application.port.out.IElectionStateRepository;
import com.sa.votacion.domain.Election;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.ResultsPublication;
import com.sa.votacion.feat.publishfinalresults.application.port.out.IFinalResultsNotificationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublishFinalResultsUseCase {
  private final IElectionQueryRepository electionRepository;
  private final IElectionResultsRepository resultsRepository;
  private final IElectionStateRepository stateRepository;
  private final IFinalResultsNotificationPort notificationPort;

  public PublishFinalResultsUseCase(
      IElectionQueryRepository electionRepository,
      IElectionResultsRepository resultsRepository,
      IElectionStateRepository stateRepository,
      IFinalResultsNotificationPort notificationPort) {
    this.electionRepository = electionRepository;
    this.resultsRepository = resultsRepository;
    this.stateRepository = stateRepository;
    this.notificationPort = notificationPort;
  }

  @Transactional
  public PublishFinalResultsResult execute(PublishFinalResultsCommand command) {
    if (command == null || command.electionId() == null || command.publicationDate() == null) {
      throw new IllegalArgumentException("Election id and publication date are required");
    }
    Election election = electionRepository.findElectionByIdForUpdate(command.electionId())
        .map(ElectionData::toDomain)
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    election.requireFinalPublicationAllowed(command.publicationDate());
    ResultsPublication publication = resultsRepository.findPublication(command.electionId());
    publication.requireReadyForFinal();
    int updated = resultsRepository.publishFinalResults(command.electionId(), command.publicationDate());
    if (updated != publication.preliminary()) {
      throw new VotacionesConflictException("Results changed while final publication was being processed");
    }
    stateRepository.changeState(election.getId(), ElectionState.PUBLICADA);
    notificationPort.finalResultsPublished(
        election.getId(), command.publishedByUserId(), command.publicationDate());
    return new PublishFinalResultsResult(
        command.electionId(), updated, command.publicationDate());
  }
}

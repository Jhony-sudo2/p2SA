package com.sa.votacion.feat.publishpreliminaryresults.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.domain.Election;
import com.sa.votacion.domain.ResultsPublication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublishPreliminaryResultsUseCase {
  private final IElectionQueryRepository electionRepository;
  private final IElectionResultsRepository resultsRepository;

  public PublishPreliminaryResultsUseCase(
      IElectionQueryRepository electionRepository, IElectionResultsRepository resultsRepository) {
    this.electionRepository = electionRepository;
    this.resultsRepository = resultsRepository;
  }

  @Transactional
  public PublishPreliminaryResultsResult execute(PublishPreliminaryResultsCommand command) {
    if (command == null || command.electionId() == null || command.publicationDate() == null) {
      throw new IllegalArgumentException("Election id and publication date are required");
    }
    Election election = electionRepository.findElectionByIdForUpdate(command.electionId())
        .map(ElectionData::toDomain)
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    election.requirePreliminaryPublicationAllowed(command.publicationDate());
    ResultsPublication publication = resultsRepository.findPublication(command.electionId());
    publication.requireReadyForPreliminary();
    int updated = resultsRepository.publishPreliminaryResults(
        command.electionId(), command.publicationDate());
    if (updated != publication.unpublished()) {
      throw new VotacionesConflictException("Results changed while preliminary publication was being processed");
    }
    return new PublishPreliminaryResultsResult(
        command.electionId(), updated, command.publicationDate());
  }
}

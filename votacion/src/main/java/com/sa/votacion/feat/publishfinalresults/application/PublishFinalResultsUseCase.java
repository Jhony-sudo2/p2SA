package com.sa.votacion.feat.publishfinalresults.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.domain.ElectionState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublishFinalResultsUseCase {
  private final IElectionQueryRepository electionRepository;
  private final IElectionResultsRepository resultsRepository;

  public PublishFinalResultsUseCase(
      IElectionQueryRepository electionRepository, IElectionResultsRepository resultsRepository) {
    this.electionRepository = electionRepository;
    this.resultsRepository = resultsRepository;
  }

  @Transactional
  public PublishFinalResultsResult execute(PublishFinalResultsCommand command) {
    if (command == null || command.electionId() == null || command.publicationDate() == null) {
      throw new IllegalArgumentException("Election id and publication date are required");
    }
    ElectionData election = electionRepository.findElectionByIdForUpdate(command.electionId())
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    if (election.state() != ElectionState.CERRADA) {
      throw new VotacionesConflictException("Final results can only be published for a closed election");
    }
    if (command.publicationDate().isBefore(election.endDate())) {
      throw new VotacionesConflictException("Final results cannot be published before the election ends");
    }
    long preliminary = resultsRepository.countByElectionAndPublicationState(
        command.electionId(), "PRELIMINAR");
    long allResults = preliminary
        + resultsRepository.countByElectionAndPublicationState(command.electionId(), "SIN_PUBLICAR")
        + resultsRepository.countByElectionAndPublicationState(command.electionId(), "DEFINITIVO");
    if (preliminary == 0 || preliminary != allResults) {
      throw new VotacionesConflictException("All results must be preliminary before final publication");
    }
    int updated = resultsRepository.publishFinalResults(command.electionId(), command.publicationDate());
    if (updated != preliminary) {
      throw new VotacionesConflictException("Results changed while final publication was being processed");
    }
    return new PublishFinalResultsResult(
        command.electionId(), updated, command.publicationDate());
  }
}

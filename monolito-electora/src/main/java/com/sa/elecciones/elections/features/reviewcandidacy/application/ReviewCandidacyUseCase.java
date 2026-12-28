package com.sa.elecciones.elections.features.reviewcandidacy.application;

import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.ReviewCompleted;
import com.sa.elecciones.elections.application.model.ReviewHistoryData;
import com.sa.elecciones.elections.application.port.out.ICandidacyRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.application.port.out.IReviewCompletionPort;
import com.sa.elecciones.elections.application.port.out.IReviewHistoryRepository;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.domain.ReviewRequest;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewCandidacyUseCase {
  private final ICandidacyRepository candidacyRepository;
  private final IElectionRepository electionRepository;
  private final IReviewHistoryRepository historyRepository;
  private final IReviewCompletionPort reviewCompletionPort;

  public ReviewCandidacyUseCase(ICandidacyRepository candidacyRepository,
      IElectionRepository electionRepository, IReviewHistoryRepository historyRepository,
      IReviewCompletionPort reviewCompletionPort) {
    this.candidacyRepository = candidacyRepository;
    this.electionRepository = electionRepository;
    this.historyRepository = historyRepository;
    this.reviewCompletionPort = reviewCompletionPort;
  }

  @Transactional
  public ReviewCandidacyResult execute(ReviewCandidacyCommand command) {
    if (command.evaluationDate() == null) {
      throw new IllegalArgumentException("Evaluation date is required");
    }
    CandidacyData candidacy = candidacyRepository.findCandidacyById(command.candidacyId())
        .orElseThrow(() -> new ElectionNotFoundException("Candidacy not found"));
    ElectionState electionState = electionRepository.findElectionByIdForUpdate(candidacy.electionId())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found")).state();
    ReviewRequest request = new ReviewRequest(candidacy.state());
    request.review(command.decision(), command.reason(), electionState);

    OffsetDateTime evaluationDate = command.evaluationDate();
    CandidacyData updated = new CandidacyData(candidacy.id(), candidacy.electionId(),
        candidacy.electionCode(), candidacy.politicalPartyId(), candidacy.partyCode(),
        candidacy.createdByUserId(), candidacy.candidateCui(), candidacy.publicOffice(),
        candidacy.municipalityCode(), candidacy.photoFileId(), candidacy.legalDocumentFileId(),
        request.getState(), candidacy.createdAt(), evaluationDate);
    CandidacyData saved = candidacyRepository.saveCandidacy(updated);
    historyRepository.saveReviewHistory(new ReviewHistoryData(null, null, candidacy.id(), candidacy.state(), request.getState(),
        command.reason(), command.reviewerId(), evaluationDate));
    reviewCompletionPort.publish(new ReviewCompleted(candidacy.createdByUserId(), "CANDIDACY",
        candidacy.id(), request.getState(), command.reason(), candidacy.photoFileId()));
    return new ReviewCandidacyResult(saved);
  }
}

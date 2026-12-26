package com.sa.votacion.feat.consultballot.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.RegisterElectoralData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IRegistrationQueryRepository;
import com.sa.votacion.domain.PublicOffice;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultBallotUseCase {
  private final IElectionQueryRepository electionRepository;
  private final IRegistrationQueryRepository registrationRepository;

  public ConsultBallotUseCase(
      IElectionQueryRepository electionRepository, IRegistrationQueryRepository registrationRepository) {
    this.electionRepository = electionRepository;
    this.registrationRepository = registrationRepository;
  }

  @Transactional(readOnly = true)
  public ConsultBallotResult execute(ConsultBallotQuery query) {
    if (query == null || query.electionId() == null || query.userId() == null) {
      throw new IllegalArgumentException("Election and authenticated user are required");
    }
    if (electionRepository.findElectionById(query.electionId()).isEmpty()) {
      throw new VotacionesNotFoundException("Election not found");
    }
    RegisterElectoralData registration = registrationRepository
        .findByElectionIdAndUserId(query.electionId(), query.userId())
        .orElseThrow(() -> new VotacionesConflictException("Voter is not registered for this election"));
    List<CandidacyData> approvedCandidates = electionRepository
        .findApprovedCandidaciesByElectionId(query.electionId());
    List<CandidacyData> presidential = approvedCandidates.stream()
        .filter(candidate -> candidate.publicOffice() == PublicOffice.PRESIDENCIA)
        .toList();
    List<CandidacyData> mayoral = approvedCandidates.stream()
        .filter(candidate -> candidate.publicOffice() == PublicOffice.ALCALDIA)
        .filter(candidate -> registration.municipalityCode().equals(candidate.municipalityCode()))
        .toList();
    if (presidential.isEmpty() || mayoral.isEmpty()) {
      throw new VotacionesConflictException("The electoral ballot is not available yet");
    }
    return new ConsultBallotResult(
        query.electionId(), registration.municipalityCode(), presidential, mayoral);
  }
}

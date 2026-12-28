package com.sa.votacion.feat.castvote.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.model.RegisterElectoralData;
import com.sa.votacion.application.model.VoterParticipationData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IRegistrationQueryRepository;
import com.sa.votacion.domain.Ballot;
import com.sa.votacion.domain.BallotCandidacy;
import com.sa.votacion.domain.BallotSelection;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.PublicOffice;
import com.sa.votacion.feat.castvote.application.port.out.ICastVoteRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CastVoteUseCase {
  private final IElectionQueryRepository electionRepository;
  private final IRegistrationQueryRepository registrationRepository;
  private final ICastVoteRepository voteRepository;

  public CastVoteUseCase(
      IElectionQueryRepository electionRepository,
      IRegistrationQueryRepository registrationRepository,
      ICastVoteRepository voteRepository) {
    this.electionRepository = electionRepository;
    this.registrationRepository = registrationRepository;
    this.voteRepository = voteRepository;
  }

  @Transactional
  public CastVoteResult execute(CastVoteCommand command) {
    if (command == null || command.electionId() == null || command.userId() == null
        || command.evaluationDate() == null) {
      throw new IllegalArgumentException("Election, authenticated user and evaluation date are required");
    }
    // Se consulta antes de bloquear la elección: así una respuesta lenta no detiene los demás votos.
    Optional<RegisterElectoralData> voterRegistration = registrationRepository
        .findByElectionIdAndUserId(command.electionId(), command.userId());
    ElectionData election = electionRepository.findElectionByIdForUpdate(command.electionId())
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    if (election.state() != ElectionState.ABIERTA) {
      throw new VotacionesConflictException("Election is not open for voting");
    }
    if (command.evaluationDate().isBefore(election.startDate())
        || !command.evaluationDate().isBefore(election.endDate())) {
      throw new VotacionesConflictException("Evaluation date is outside the voting period");
    }
    RegisterElectoralData registration = voterRegistration
        .orElseThrow(() -> new VotacionesConflictException("Voter is not registered for this election"));
    if (voteRepository.hasVoterParticipated(command.electionId(), command.userId())) {
      throw new VotacionesConflictException("The voter has already voted in this election");
    }

    Ballot ballot = Ballot.cast(
        election.id(),
        registration.municipalityCode(),
        toSelections(command.selections()),
        findApprovedCandidacies(election.id()));
    VoterParticipationData participation = new VoterParticipationData(
        election.id(), command.userId(), registration.electoralTableId(), command.evaluationDate());
    voteRepository.saveParticipationAndAnonymousBallot(participation, ballot);
    return new CastVoteResult(election.id(), command.evaluationDate(), true);
  }

  private List<BallotSelection> toSelections(List<VoteSelectionCommand> requestedSelections) {
    List<BallotSelection> selections = new ArrayList<>();
    for (VoteSelectionCommand requested : requestedSelections) {
      if (requested == null || requested.publicOffice() == null || requested.blank() == null) {
        throw new IllegalArgumentException("Every selection requires a public office and blank flag");
      }
      selections.add(new BallotSelection(
          toPublicOffice(requested.publicOffice()), requested.candidacyId(), requested.blank()));
    }
    return selections;
  }

  private PublicOffice toPublicOffice(String publicOffice) {
    try {
      return PublicOffice.valueOf(publicOffice.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("Public office must be PRESIDENCIA or ALCALDIA");
    }
  }

  private List<BallotCandidacy> findApprovedCandidacies(Long electionId) {
    List<BallotCandidacy> candidacies = new ArrayList<>();
    for (CandidacyData candidacy : electionRepository.findApprovedCandidaciesByElectionId(electionId)) {
      candidacies.add(new BallotCandidacy(
          candidacy.id(), candidacy.publicOffice(), candidacy.municipalityCode()));
    }
    return candidacies;
  }
}

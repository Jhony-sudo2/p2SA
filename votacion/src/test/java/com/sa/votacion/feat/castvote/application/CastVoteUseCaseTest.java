package com.sa.votacion.feat.castvote.application;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.model.VoterParticipationData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IRegistrationQueryRepository;
import com.sa.votacion.domain.Ballot;
import com.sa.votacion.domain.BallotRejectedException;
import com.sa.votacion.domain.BallotSelection;
import com.sa.votacion.domain.ElectionRuleException;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.PublicOffice;
import com.sa.votacion.feat.castvote.application.port.out.ICastVoteRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CastVoteUseCaseTest {
  @Mock private IElectionQueryRepository electionRepository;
  @Mock private IRegistrationQueryRepository registrationRepository;
  @Mock private ICastVoteRepository voteRepository;
  @InjectMocks private CastVoteUseCase useCase;

  @Test
  void savesOneParticipationAndAnAnonymousBallotIncludingBlankSelections() {
    givenVoterCanVote();
    CastVoteCommand command = command(List.of(
        new VoteSelectionCommand("PRESIDENCIA", 201L, false),
        new VoteSelectionCommand("ALCALDIA", null, true)));

    CastVoteResult result = useCase.execute(command);

    assertTrue(result.accepted());
    assertEquals(VOTE_DATE, result.acceptedAt());
    ArgumentCaptor<VoterParticipationData> participationCaptor =
        ArgumentCaptor.forClass(VoterParticipationData.class);
    ArgumentCaptor<Ballot> ballotCaptor = ArgumentCaptor.forClass(Ballot.class);
    verify(voteRepository).saveParticipationAndAnonymousBallot(
        participationCaptor.capture(), ballotCaptor.capture());
    assertEquals(USER_ID, participationCaptor.getValue().userId());
    assertEquals(TABLE_ID, participationCaptor.getValue().electoralTableId());
    assertEquals(VOTE_DATE, participationCaptor.getValue().votedAt());
    Ballot ballot = ballotCaptor.getValue();
    assertEquals(MUNICIPALITY_CODE, ballot.getMunicipalityCode());
    assertEquals(2, ballot.getSelections().size());
    BallotSelection blankSelection = ballot.getSelections().get(1);
    assertEquals(PublicOffice.ALCALDIA, blankSelection.publicOffice());
    assertTrue(blankSelection.blank());
    assertTrue(blankSelection.candidacyId() == null);
  }

  @Test
  void rejectsVotesBeforeTheElectionStarts() {
    givenElectionOpen();
    CastVoteCommand command = new CastVoteCommand(
        ELECTION_ID, USER_ID, ELECTION_START.minusSeconds(1), validSelections());

    assertThrows(ElectionRuleException.class, () -> useCase.execute(command));

    verify(voteRepository, never()).saveParticipationAndAnonymousBallot(
        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void rejectsVotesAtTheElectionEnd() {
    givenElectionOpen();
    CastVoteCommand command = new CastVoteCommand(ELECTION_ID, USER_ID, ELECTION_END, validSelections());

    assertThrows(ElectionRuleException.class, () -> useCase.execute(command));

    verify(voteRepository, never()).saveParticipationAndAnonymousBallot(
        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void rejectsVotingWhenElectionIsClosed() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.CERRADA)));

    assertThrows(ElectionRuleException.class,
        () -> useCase.execute(new CastVoteCommand(ELECTION_ID, USER_ID, VOTE_DATE, validSelections())));

    verify(voteRepository, never()).hasVoterParticipated(ELECTION_ID, USER_ID);
  }

  @Test
  void rejectsVoterWithoutRegistration() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.ABIERTA)));
    when(registrationRepository.findByElectionIdAndUserId(ELECTION_ID, USER_ID))
        .thenReturn(Optional.empty());

    assertThrows(VotacionesConflictException.class,
        () -> useCase.execute(new CastVoteCommand(ELECTION_ID, USER_ID, VOTE_DATE, validSelections())));

    verify(voteRepository, never()).hasVoterParticipated(ELECTION_ID, USER_ID);
  }

  @Test
  void rejectsSecondVoteForTheSameElection() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.ABIERTA)));
    when(registrationRepository.findByElectionIdAndUserId(ELECTION_ID, USER_ID))
        .thenReturn(Optional.of(registration()));
    when(voteRepository.hasVoterParticipated(ELECTION_ID, USER_ID)).thenReturn(true);

    assertThrows(VotacionesConflictException.class,
        () -> useCase.execute(new CastVoteCommand(ELECTION_ID, USER_ID, VOTE_DATE, validSelections())));

    verify(voteRepository, never()).saveParticipationAndAnonymousBallot(
        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void requiresOneSelectionForEachOffice() {
    givenVoterRegisteredAndHasNotVoted();
    CastVoteCommand command = command(List.of(new VoteSelectionCommand("PRESIDENCIA", 201L, false)));

    assertThrows(IllegalArgumentException.class, () -> useCase.execute(command));
  }

  @Test
  void rejectsCandidacyThatBelongsToAnotherOffice() {
    givenVoterCanVote();
    CastVoteCommand command = command(List.of(
        new VoteSelectionCommand("PRESIDENCIA", 202L, false),
        new VoteSelectionCommand("ALCALDIA", 203L, false)));

    assertThrows(BallotRejectedException.class, () -> useCase.execute(command));
  }

  @Test
  void rejectsMayoralCandidacyOutsideTheVotersMunicipality() {
    givenVoterCanVote();
    CastVoteCommand command = command(List.of(
        new VoteSelectionCommand("PRESIDENCIA", 201L, false),
        new VoteSelectionCommand("ALCALDIA", 204L, false)));

    assertThrows(BallotRejectedException.class, () -> useCase.execute(command));
  }

  @Test
  void rejectsBlankSelectionThatIncludesACandidacy() {
    givenVoterRegisteredAndHasNotVoted();
    CastVoteCommand command = command(List.of(
        new VoteSelectionCommand("PRESIDENCIA", 201L, false),
        new VoteSelectionCommand("ALCALDIA", 202L, true)));

    assertThrows(IllegalArgumentException.class, () -> useCase.execute(command));
  }

  private void givenVoterCanVote() {
    givenVoterRegisteredAndHasNotVoted();
    when(electionRepository.findApprovedCandidaciesByElectionId(ELECTION_ID)).thenReturn(List.of(
        candidacy(201L, PublicOffice.PRESIDENCIA, null),
        candidacy(202L, PublicOffice.ALCALDIA, MUNICIPALITY_CODE),
        candidacy(203L, PublicOffice.PRESIDENCIA, null),
        candidacy(204L, PublicOffice.ALCALDIA, "0201")));
  }

  private void givenElectionOpen() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.ABIERTA)));
  }

  private void givenVoterRegisteredAndHasNotVoted() {
    givenElectionOpen();
    when(registrationRepository.findByElectionIdAndUserId(ELECTION_ID, USER_ID))
        .thenReturn(Optional.of(registration()));
    when(voteRepository.hasVoterParticipated(ELECTION_ID, USER_ID)).thenReturn(false);
  }

  private CastVoteCommand command(List<VoteSelectionCommand> selections) {
    return new CastVoteCommand(ELECTION_ID, USER_ID, VOTE_DATE, selections);
  }

  private List<VoteSelectionCommand> validSelections() {
    return List.of(
        new VoteSelectionCommand("PRESIDENCIA", 201L, false),
        new VoteSelectionCommand("ALCALDIA", 202L, false));
  }
}

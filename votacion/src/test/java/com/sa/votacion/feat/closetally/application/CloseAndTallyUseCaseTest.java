package com.sa.votacion.feat.closetally.application;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.model.BallotSelectionCountData;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.model.ElectionResultData;
import com.sa.votacion.application.model.ElectionResultDetailData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.application.port.out.IElectionStateRepository;
import com.sa.votacion.application.port.out.IProcessedEventRepository;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.PublicOffice;
import com.sa.votacion.feat.closetally.application.port.out.ICloseAndTallyRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CloseAndTallyUseCaseTest {
  private static final UUID EVENT_ID = UUID.randomUUID();

  @Mock private IElectionQueryRepository electionRepository;
  @Mock private IElectionStateRepository stateRepository;
  @Mock private IProcessedEventRepository processedEventRepository;
  @Mock private ICloseAndTallyRepository tallyRepository;
  @Mock private IElectionResultsRepository resultsRepository;
  @InjectMocks private CloseAndTallyUseCase useCase;

  @Test
  void calculatesNationalDepartmentAndMunicipalResultsIncludingBlankVotes() {
    givenOpenElection();
    when(electionRepository.findApprovedCandidaciesByElectionId(ELECTION_ID)).thenReturn(List.of(
        candidacy(201L, PublicOffice.PRESIDENCIA, null),
        candidacy(202L, PublicOffice.PRESIDENCIA, null),
        candidacy(203L, PublicOffice.ALCALDIA, MUNICIPALITY_CODE)));
    when(tallyRepository.findSelectionCounts(ELECTION_ID)).thenReturn(List.of(
        new BallotSelectionCountData(MUNICIPALITY_CODE, PublicOffice.PRESIDENCIA, 201L, false, 2),
        new BallotSelectionCountData(MUNICIPALITY_CODE, PublicOffice.PRESIDENCIA, 202L, false, 1),
        new BallotSelectionCountData(MUNICIPALITY_CODE, PublicOffice.PRESIDENCIA, null, true, 1),
        new BallotSelectionCountData(MUNICIPALITY_CODE, PublicOffice.ALCALDIA, 203L, false, 3),
        new BallotSelectionCountData(MUNICIPALITY_CODE, PublicOffice.ALCALDIA, null, true, 1)));
    when(tallyRepository.countAcceptedBallots(ELECTION_ID)).thenReturn(4L);
    when(tallyRepository.countAcceptedBallotsByMunicipality(ELECTION_ID, MUNICIPALITY_CODE))
        .thenReturn(4L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "SIN_PUBLICAR"))
        .thenReturn(0L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "PRELIMINAR"))
        .thenReturn(0L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "DEFINITIVO"))
        .thenReturn(0L);

    useCase.execute(command(ELECTION_END));

    verify(stateRepository).changeState(ELECTION_ID, ElectionState.CERRADA);
    ArgumentCaptor<List> resultCaptor = ArgumentCaptor.forClass(List.class);
    verify(resultsRepository).saveCalculatedResults(resultCaptor.capture());
    List<?> savedResults = resultCaptor.getValue();
    assertEquals(4, savedResults.size());
    ElectionResultData national = findResult(savedResults, PublicOffice.PRESIDENCIA, "NACIONAL", "NACIONAL");
    assertEquals(4L, national.totalVotes());
    assertEquals(1L, national.blankVotes());
    assertEquals(new BigDecimal("25.00"), national.blankPercentage());
    assertEquals(new BigDecimal("50.00"), findDetail(national, 201L).percentage());
    assertEquals(new BigDecimal("25.00"), findDetail(national, 202L).percentage());
    ElectionResultData mayoral = findResult(savedResults, PublicOffice.ALCALDIA, "MUNICIPAL", MUNICIPALITY_CODE);
    assertEquals(3L, findDetail(mayoral, 203L).votes());
    assertEquals(new BigDecimal("75.00"), findDetail(mayoral, 203L).percentage());
    assertEquals("SIN_PUBLICAR", mayoral.publicationState());
    assertEquals(ELECTION_END, mayoral.calculatedAt());
  }

  @Test
  void rejectsTallyBeforeSubmittedClosingDate() {
    when(processedEventRepository.registerIfNew(EVENT_ID)).thenReturn(true);
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.ABIERTA)));

    assertThrows(VotacionesConflictException.class,
        () -> useCase.execute(command(ELECTION_END.minusSeconds(1))));

    verify(resultsRepository, never()).saveCalculatedResults(anyList());
  }

  @Test
  void refusesToCalculateResultsTwice() {
    givenOpenElection();
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "SIN_PUBLICAR"))
        .thenReturn(1L);

    assertThrows(VotacionesConflictException.class,
        () -> useCase.execute(command(ELECTION_END)));

    verify(tallyRepository, never()).findSelectionCounts(ELECTION_ID);
  }

  @Test
  void keepsMunicipalitiesWithoutVotesAndGroupsThemByDepartment() {
    givenOpenElection();
    when(electionRepository.findApprovedCandidaciesByElectionId(ELECTION_ID)).thenReturn(List.of(
        candidacy(201L, PublicOffice.PRESIDENCIA, null),
        candidacy(203L, PublicOffice.ALCALDIA, "0101"),
        candidacy(204L, PublicOffice.ALCALDIA, "0102"),
        candidacy(205L, PublicOffice.ALCALDIA, "0901")));
    when(tallyRepository.findSelectionCounts(ELECTION_ID)).thenReturn(List.of(
        new BallotSelectionCountData("0101", PublicOffice.PRESIDENCIA, 201L, false, 2),
        new BallotSelectionCountData("0101", PublicOffice.ALCALDIA, 203L, false, 2),
        new BallotSelectionCountData("0102", PublicOffice.PRESIDENCIA, 201L, false, 1),
        new BallotSelectionCountData("0102", PublicOffice.ALCALDIA, null, true, 1)));
    when(tallyRepository.countAcceptedBallots(ELECTION_ID)).thenReturn(3L);
    when(tallyRepository.countAcceptedBallotsByMunicipality(ELECTION_ID, "0101")).thenReturn(2L);
    when(tallyRepository.countAcceptedBallotsByMunicipality(ELECTION_ID, "0102")).thenReturn(1L);
    when(tallyRepository.countAcceptedBallotsByMunicipality(ELECTION_ID, "0901")).thenReturn(0L);

    useCase.execute(command(ELECTION_END));

    ArgumentCaptor<List> resultCaptor = ArgumentCaptor.forClass(List.class);
    verify(resultsRepository).saveCalculatedResults(resultCaptor.capture());
    List<?> savedResults = resultCaptor.getValue();
    assertEquals(3L, findResult(savedResults, PublicOffice.PRESIDENCIA, "DEPARTAMENTAL", "01").totalVotes());
    assertEquals(0L, findResult(savedResults, PublicOffice.PRESIDENCIA, "DEPARTAMENTAL", "09").totalVotes());
    ElectionResultData withoutVotes = findResult(savedResults, PublicOffice.ALCALDIA, "MUNICIPAL", "0901");
    assertEquals(0L, findDetail(withoutVotes, 205L).votes());
  }

  @Test
  void failsInsteadOfLosingVotesOfAnUnknownMunicipality() {
    givenOpenElection();
    when(electionRepository.findApprovedCandidaciesByElectionId(ELECTION_ID))
        .thenReturn(List.of(candidacy(203L, PublicOffice.ALCALDIA, MUNICIPALITY_CODE)));
    when(tallyRepository.findSelectionCounts(ELECTION_ID)).thenReturn(List.of(
        new BallotSelectionCountData("9999", PublicOffice.ALCALDIA, null, true, 1)));

    assertThrows(VotacionesConflictException.class, () -> useCase.execute(command(ELECTION_END)));

    verify(resultsRepository, never()).saveCalculatedResults(anyList());
  }

  @Test
  void aDuplicatedEventIsNotTalliedAgain() {
    when(processedEventRepository.registerIfNew(EVENT_ID)).thenReturn(false);

    useCase.execute(command(ELECTION_END));

    verifyNoInteractions(electionRepository, stateRepository, tallyRepository, resultsRepository);
  }

  private CloseAndTallyCommand command(OffsetDateTime evaluationDate) {
    return new CloseAndTallyCommand(EVENT_ID, ELECTION_ID, evaluationDate);
  }

  private void givenOpenElection() {
    when(processedEventRepository.registerIfNew(EVENT_ID)).thenReturn(true);
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.ABIERTA)));
  }

  private ElectionResultData findResult(
      List<?> results, PublicOffice office, String scope, String scopeCode) {
    return results.stream()
        .map(ElectionResultData.class::cast)
        .filter(row -> row.publicOffice() == office)
        .filter(row -> scope.equals(row.scope()) && scopeCode.equals(row.scopeCode()))
        .findFirst()
        .orElseThrow();
  }

  private ElectionResultDetailData findDetail(ElectionResultData result, Long candidacyId) {
    return result.details().stream()
        .filter(detail -> candidacyId.equals(detail.candidacyId()))
        .findFirst()
        .orElseThrow();
  }
}

package com.sa.elecciones.elections;

import static com.sa.elecciones.elections.ElectionTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.ElectionChangeData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.port.out.IElectionChangeRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.domain.PoliticalState;
import com.sa.elecciones.elections.domain.PublicOffice;
import com.sa.elecciones.elections.features.changeelectionstate.application.BallotCandidacyData;
import com.sa.elecciones.elections.features.changeelectionstate.application.ChangeElectionStateCommand;
import com.sa.elecciones.elections.features.changeelectionstate.application.ChangeElectionStateUseCase;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IChangeElectionStateRepository;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IElectionStateNotificationPort;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChangeElectionStateUseCaseTest {
  @Mock private IElectionRepository electionRepository;
  @Mock private IChangeElectionStateRepository changeRepository;
  @Mock private IElectionChangeRepository electionChangeRepository;
  @Mock private IElectionStateNotificationPort notificationPort;

  @InjectMocks
  private ChangeElectionStateUseCase useCase;

  @Test
  void scheduledElectionCannotOpenBeforeItsStartDate() {
    givenCurrentState(ElectionState.PROGRAMADA);
    ChangeElectionStateCommand command = command(ELECTION_START.minusSeconds(1));

    assertThrows(ElectionConflictException.class, () -> useCase.execute(command));

    verify(electionRepository, never()).saveElection(any(ElectionData.class));
    verify(electionChangeRepository, never()).saveElectionChange(any(ElectionChangeData.class));
  }

  @Test
  void scheduledElectionOpensAtItsStartDateAndRecordsTheSubmittedDate() {
    givenCurrentState(ElectionState.PROGRAMADA);
    when(electionRepository.saveElection(any(ElectionData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(electionChangeRepository.saveElectionChange(any(ElectionChangeData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    useCase.execute(command(ELECTION_START));

    ArgumentCaptor<ElectionData> electionCaptor = ArgumentCaptor.forClass(ElectionData.class);
    verify(electionRepository).saveElection(electionCaptor.capture());
    assertEquals(ElectionState.ABIERTA, electionCaptor.getValue().state());
    assertEquals(ELECTION_START, electionCaptor.getValue().updatedAt());
    verify(notificationPort).electionOpened(1L, ELECTION_START);
  }

  @Test
  void scheduledElectionCannotOpenAtOrAfterItsEndDate() {
    givenCurrentState(ElectionState.PROGRAMADA);

    assertThrows(ElectionConflictException.class, () -> useCase.execute(command(ELECTION_END)));

    verify(electionRepository, never()).saveElection(any(ElectionData.class));
  }

  @Test
  void openElectionClosesAtEndDateAndAnnouncesIt() {
    givenCurrentState(ElectionState.ABIERTA);
    when(electionRepository.saveElection(any(ElectionData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(electionChangeRepository.saveElectionChange(any(ElectionChangeData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    useCase.execute(command(ELECTION_END));

    verify(notificationPort).electionClosed(1L, ELECTION_END);
    ArgumentCaptor<ElectionChangeData> changeCaptor = ArgumentCaptor.forClass(ElectionChangeData.class);
    verify(electionChangeRepository).saveElectionChange(changeCaptor.capture());
    assertEquals(ELECTION_END, changeCaptor.getValue().changedAt());
    assertEquals(ElectionState.CERRADA, changeCaptor.getValue().newState());
  }

  @Test
  void configurationCannotBeScheduledBeforeCandidacyRegistrationDeadline() {
    givenCurrentState(ElectionState.CONFIGURACION);

    assertThrows(ElectionConflictException.class,
        () -> useCase.execute(command(CANDIDACY_DEADLINE.minusSeconds(1))));

    verify(changeRepository, never()).hasApprovedPresidency(1L);
    verify(electionRepository, never()).saveElection(any(ElectionData.class));
  }

  @Test
  void configurationCanBeScheduledAtCandidacyDeadlineBeforeVoterRegistrationDeadline() {
    givenCurrentState(ElectionState.CONFIGURACION);
    when(changeRepository.hasApprovedPresidency(1L)).thenReturn(true);
    when(changeRepository.hasAnyStation(1L)).thenReturn(true);
    when(changeRepository.everyStationHasTable(1L)).thenReturn(true);
    when(changeRepository.findStationsByElectionId(1L)).thenReturn(List.of());
    when(electionRepository.saveElection(any(ElectionData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(electionChangeRepository.saveElectionChange(any(ElectionChangeData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    useCase.execute(command(CANDIDACY_DEADLINE));

    ArgumentCaptor<ElectionData> captor = ArgumentCaptor.forClass(ElectionData.class);
    verify(electionRepository).saveElection(captor.capture());
    assertEquals(ElectionState.PROGRAMADA, captor.getValue().state());
    assertEquals(CANDIDACY_DEADLINE, captor.getValue().updatedAt());
    verify(changeRepository, never()).hasApprovedOffice(1L, PublicOffice.ALCALDIA, "0101");
  }

  @Test
  void schedulingAnnouncesTheFrozenBallotWithTheDepartmentOfEachMunicipality() {
    givenCurrentState(ElectionState.CONFIGURACION);
    givenElectionCanBeScheduled();
    when(changeRepository.findApprovedCandidaciesByElectionId(1L)).thenReturn(List.of(
        approvedCandidacy(20L, PublicOffice.PRESIDENCIA, null),
        approvedCandidacy(21L, PublicOffice.ALCALDIA, "0101")));

    useCase.execute(command(CANDIDACY_DEADLINE));

    ArgumentCaptor<List<BallotCandidacyData>> candidacies = ArgumentCaptor.captor();
    verify(notificationPort).electionScheduled(
        any(ElectionData.class), candidacies.capture(), eq(CANDIDACY_DEADLINE));
    assertEquals(2, candidacies.getValue().size());
    assertNull(candidacies.getValue().get(0).departmentCode());
    assertEquals("0101", candidacies.getValue().get(1).municipalityCode());
    assertEquals("01", candidacies.getValue().get(1).departmentCode());
  }

  @Test
  void cannotScheduleWhenAMayoralCandidacyHasNoPollingStation() {
    givenCurrentState(ElectionState.CONFIGURACION);
    givenElectionCanBeScheduled();
    when(changeRepository.findApprovedCandidaciesByElectionId(1L)).thenReturn(List.of(
        approvedCandidacy(21L, PublicOffice.ALCALDIA, "0201")));

    assertThrows(ElectionConflictException.class, () -> useCase.execute(command(CANDIDACY_DEADLINE)));

    verifyNoInteractions(notificationPort);
  }

  @Test
  void closedElectionIsNotPublishedByChangingItsState() {
    givenCurrentState(ElectionState.CERRADA);

    assertThrows(ElectionConflictException.class,
        () -> useCase.execute(command(ELECTION_END.plusMinutes(10))));

    verify(electionRepository, never()).saveElection(any(ElectionData.class));
    verifyNoInteractions(notificationPort);
  }

  private void givenElectionCanBeScheduled() {
    when(changeRepository.hasApprovedPresidency(1L)).thenReturn(true);
    when(changeRepository.hasAnyStation(1L)).thenReturn(true);
    when(changeRepository.everyStationHasTable(1L)).thenReturn(true);
    when(changeRepository.findStationsByElectionId(1L)).thenReturn(List.of(station()));
    when(changeRepository.hasApprovedOffice(1L, PublicOffice.ALCALDIA, "0101")).thenReturn(true);
    when(electionRepository.saveElection(any(ElectionData.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
  }

  private CandidacyData approvedCandidacy(Long id, PublicOffice office, String municipalityCode) {
    return new CandidacyData(id, 1L, ELECTION_CODE, 10L, "PAR-001", 7L, "1234567890123", office,
        municipalityCode, "photo-1", "legal-1", PoliticalState.APROBADO, CANDIDACY_DEADLINE, null);
  }

  private void givenCurrentState(ElectionState state) {
    when(electionRepository.findElectionByCodeForUpdate(ELECTION_CODE))
        .thenReturn(Optional.of(election(state)));
  }

  private ChangeElectionStateCommand command(OffsetDateTime evaluationDate) {
    return new ChangeElectionStateCommand(ELECTION_CODE, 90L, evaluationDate);
  }
}

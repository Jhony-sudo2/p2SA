package com.sa.votacion.feat.publishfinalresults.application;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.application.port.out.IElectionStateRepository;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.feat.publishfinalresults.application.port.out.IFinalResultsNotificationPort;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PublishFinalResultsUseCaseTest {
  private static final Long ADMIN_ID = 90L;

  @Mock private IElectionQueryRepository electionRepository;
  @Mock private IElectionResultsRepository resultsRepository;
  @Mock private IElectionStateRepository stateRepository;
  @Mock private IFinalResultsNotificationPort notificationPort;
  @InjectMocks private PublishFinalResultsUseCase useCase;

  @Test
  void publishesPreliminaryResultsAsDefinitiveWithoutRetallying() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.CERRADA)));
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "PRELIMINAR"))
        .thenReturn(4L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "SIN_PUBLICAR"))
        .thenReturn(0L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "DEFINITIVO"))
        .thenReturn(0L);
    when(resultsRepository.publishFinalResults(ELECTION_ID, ELECTION_END)).thenReturn(4);

    PublishFinalResultsResult result = useCase.execute(
        new PublishFinalResultsCommand(ELECTION_ID, ADMIN_ID, ELECTION_END));

    assertEquals(4, result.publishedResultRows());
    assertEquals(ELECTION_END, result.publishedAt());
    verify(resultsRepository).publishFinalResults(ELECTION_ID, ELECTION_END);
    verify(stateRepository).changeState(ELECTION_ID, ElectionState.PUBLICADA);
    verify(notificationPort).finalResultsPublished(ELECTION_ID, ADMIN_ID, ELECTION_END);
  }

  @Test
  void requiresEveryResultToBePreliminaryBeforeFinalPublication() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.CERRADA)));
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "PRELIMINAR"))
        .thenReturn(3L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "SIN_PUBLICAR"))
        .thenReturn(1L);
    when(resultsRepository.countByElectionAndPublicationState(ELECTION_ID, "DEFINITIVO"))
        .thenReturn(0L);

    assertThrows(VotacionesConflictException.class,
        () -> useCase.execute(new PublishFinalResultsCommand(ELECTION_ID, ADMIN_ID, ELECTION_END)));

    verify(resultsRepository, never()).publishFinalResults(
        org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any());
    verifyNoInteractions(stateRepository, notificationPort);
  }

  @Test
  void rejectsPublishingFinalResultsBeforeElectionEnd() {
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.CERRADA)));

    assertThrows(VotacionesConflictException.class,
        () -> useCase.execute(new PublishFinalResultsCommand(
            ELECTION_ID, ADMIN_ID, ELECTION_END.minusSeconds(1))));

    verify(resultsRepository, never()).countByElectionAndPublicationState(
        org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString());
  }
}

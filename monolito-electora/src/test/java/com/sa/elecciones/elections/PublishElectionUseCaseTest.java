package com.sa.elecciones.elections;

import static com.sa.elecciones.elections.ElectionTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.model.ElectionChangeData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.port.out.IElectionChangeRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.application.port.out.IProcessedEventRepository;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.features.publishelection.application.PublishElectionCommand;
import com.sa.elecciones.elections.features.publishelection.application.PublishElectionUseCase;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PublishElectionUseCaseTest {
  private static final OffsetDateTime PUBLICATION_DATE = ELECTION_END.plusHours(3);
  private static final PublishElectionCommand COMMAND =
      new PublishElectionCommand(UUID.randomUUID(), 1L, 90L, PUBLICATION_DATE);

  @Mock private IElectionRepository electionRepository;
  @Mock private IElectionChangeRepository electionChangeRepository;
  @Mock private IProcessedEventRepository processedEventRepository;

  @InjectMocks
  private PublishElectionUseCase useCase;

  @Test
  void aClosedElectionBecomesPublishedWithTheDateAndUserOfTheEvent() {
    when(processedEventRepository.registerIfNew(COMMAND.eventId())).thenReturn(true);
    givenElection(ElectionState.CERRADA);

    useCase.execute(COMMAND);

    ArgumentCaptor<ElectionData> election = ArgumentCaptor.forClass(ElectionData.class);
    verify(electionRepository).saveElection(election.capture());
    assertEquals(ElectionState.PUBLICADA, election.getValue().state());
    assertEquals(PUBLICATION_DATE, election.getValue().updatedAt());
    ArgumentCaptor<ElectionChangeData> change = ArgumentCaptor.forClass(ElectionChangeData.class);
    verify(electionChangeRepository).saveElectionChange(change.capture());
    assertEquals(90L, change.getValue().changedByUserId());
    assertEquals(PUBLICATION_DATE, change.getValue().changedAt());
  }

  @Test
  void aDuplicatedEventHasNoSecondEffect() {
    when(processedEventRepository.registerIfNew(COMMAND.eventId())).thenReturn(true, false);
    givenElection(ElectionState.CERRADA);

    useCase.execute(COMMAND);
    useCase.execute(COMMAND);

    verify(electionRepository, times(1)).saveElection(any(ElectionData.class));
    verify(electionChangeRepository, times(1)).saveElectionChange(any(ElectionChangeData.class));
  }

  @Test
  void anElectionThatIsNotClosedCannotBePublished() {
    when(processedEventRepository.registerIfNew(COMMAND.eventId())).thenReturn(true);
    givenElection(ElectionState.ABIERTA);

    assertThrows(ElectionConflictException.class, () -> useCase.execute(COMMAND));

    verify(electionRepository, never()).saveElection(any(ElectionData.class));
  }

  private void givenElection(ElectionState state) {
    when(electionRepository.findElectionByIdForUpdate(1L)).thenReturn(Optional.of(election(state)));
  }
}

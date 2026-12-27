package com.sa.votacion.feat.openelection.application;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionStateRepository;
import com.sa.votacion.application.port.out.IProcessedEventRepository;
import com.sa.votacion.domain.ElectionState;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OpenElectionUseCaseTest {
  private static final OpenElectionCommand COMMAND =
      new OpenElectionCommand(UUID.randomUUID(), ELECTION_ID);

  @Mock private IElectionQueryRepository electionRepository;
  @Mock private IElectionStateRepository stateRepository;
  @Mock private IProcessedEventRepository processedEventRepository;
  @InjectMocks private OpenElectionUseCase useCase;

  @Test
  void opensTheElectionOnlyOnceWhenTheEventIsDuplicated() {
    when(processedEventRepository.registerIfNew(COMMAND.eventId())).thenReturn(true, false);
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.PROGRAMADA)));

    useCase.execute(COMMAND);
    useCase.execute(COMMAND);

    verify(stateRepository, times(1)).changeState(ELECTION_ID, ElectionState.ABIERTA);
  }

  @Test
  void failsSoTheEventIsRetriedWhenTheElectionHasNotArrivedYet() {
    when(processedEventRepository.registerIfNew(COMMAND.eventId())).thenReturn(true);
    when(electionRepository.findElectionByIdForUpdate(ELECTION_ID)).thenReturn(Optional.empty());

    assertThrows(VotacionesNotFoundException.class, () -> useCase.execute(COMMAND));

    verifyNoInteractions(stateRepository);
  }
}

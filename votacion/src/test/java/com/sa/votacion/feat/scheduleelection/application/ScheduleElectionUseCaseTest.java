package com.sa.votacion.feat.scheduleelection.application;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.port.out.IProcessedEventRepository;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.PublicOffice;
import com.sa.votacion.feat.scheduleelection.application.port.out.IScheduleElectionRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScheduleElectionUseCaseTest {
  @Mock private IScheduleElectionRepository electionRepository;
  @Mock private IProcessedEventRepository processedEventRepository;
  @InjectMocks private ScheduleElectionUseCase useCase;

  @Test
  void savesTheFrozenBallotOnlyOnceWhenTheEventIsDuplicated() {
    ScheduleElectionCommand command = new ScheduleElectionCommand(
        UUID.randomUUID(), election(ElectionState.PROGRAMADA),
        List.of(candidacy(201L, PublicOffice.ALCALDIA, MUNICIPALITY_CODE)));
    when(processedEventRepository.registerIfNew(command.eventId())).thenReturn(true, false);

    useCase.execute(command);
    useCase.execute(command);

    verify(electionRepository, times(1))
        .saveScheduledElection(command.election(), command.candidacies());
  }
}

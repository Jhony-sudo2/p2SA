package com.sa.empadronamiento.feat.scheduleelection.application;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.port.out.IProcessedEventRepository;
import com.sa.empadronamiento.domain.ElectionState;
import com.sa.empadronamiento.feat.scheduleelection.application.port.out.IScheduleElectionRepository;
import java.time.OffsetDateTime;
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
  void savesTheElectionOnlyOnceWhenTheEventIsDuplicated() {
    ElectionData election = new ElectionData(
        1L, "ELECCION-2027", "Elección 2027",
        OffsetDateTime.parse("2027-05-31T23:59:59-06:00"),
        OffsetDateTime.parse("2027-06-20T07:00:00-06:00"),
        ElectionState.PROGRAMADA);
    ScheduleElectionCommand command = new ScheduleElectionCommand(UUID.randomUUID(), election);
    when(processedEventRepository.registerIfNew(command.eventId())).thenReturn(true, false);

    useCase.execute(command);
    useCase.execute(command);

    verify(electionRepository, times(1)).saveScheduledElection(election);
  }
}

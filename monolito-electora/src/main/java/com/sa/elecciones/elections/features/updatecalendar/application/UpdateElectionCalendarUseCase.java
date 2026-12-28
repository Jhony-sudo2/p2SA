package com.sa.elecciones.elections.features.updatecalendar.application;

import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.domain.Election;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateElectionCalendarUseCase {
  private final IElectionRepository electionRepository;

  public UpdateElectionCalendarUseCase(IElectionRepository electionRepository) {
    this.electionRepository = electionRepository;
  }

  @Transactional
  public UpdateElectionCalendarResult execute(String code, UpdateCalendarCommand command) {
    Election election = electionRepository.findElectionByCode(code)
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"))
        .toDomain();
    election.changeCalendar(command.partyRegistrationDeadline(),
        command.candidacyRegistrationDeadline(), command.voterRegistrationDeadline(),
        command.startDate(), command.endDate(), command.evaluationDate());
    return new UpdateElectionCalendarResult(
        electionRepository.saveElection(ElectionData.from(election)));
  }
}

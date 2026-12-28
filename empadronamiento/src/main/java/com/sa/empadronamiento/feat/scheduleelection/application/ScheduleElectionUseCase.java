package com.sa.empadronamiento.feat.scheduleelection.application;

import com.sa.empadronamiento.application.port.out.IProcessedEventRepository;
import com.sa.empadronamiento.feat.scheduleelection.application.port.out.IScheduleElectionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Guarda la copia local de la elección, que habilita el empadronamiento hasta su fecha límite. */
@Service
public class ScheduleElectionUseCase {
  private static final Logger LOGGER = LoggerFactory.getLogger(ScheduleElectionUseCase.class);

  private final IScheduleElectionRepository electionRepository;
  private final IProcessedEventRepository processedEventRepository;

  public ScheduleElectionUseCase(
      IScheduleElectionRepository electionRepository,
      IProcessedEventRepository processedEventRepository) {
    this.electionRepository = electionRepository;
    this.processedEventRepository = processedEventRepository;
  }

  @Transactional
  public void execute(ScheduleElectionCommand command) {
    if (!processedEventRepository.registerIfNew(command.eventId())) {
      LOGGER.info("Duplicate event ignored event={}", command.eventId());
      return;
    }
    electionRepository.saveScheduledElection(command.election());
  }
}

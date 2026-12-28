package com.sa.empadronamiento.feat.scheduleelection.events;

import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.domain.ElectionState;
import com.sa.empadronamiento.feat.scheduleelection.application.ScheduleElectionCommand;
import com.sa.empadronamiento.feat.scheduleelection.application.ScheduleElectionUseCase;
import com.sa.empadronamiento.shared.configs.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en un comando para el caso de uso. */
@Component
public class EleccionProgramadaListener {
  private static final Logger LOGGER = LoggerFactory.getLogger(EleccionProgramadaListener.class);
  private static final int SUPPORTED_VERSION = 1;

  private final ScheduleElectionUseCase scheduleElectionUseCase;

  public EleccionProgramadaListener(ScheduleElectionUseCase scheduleElectionUseCase) {
    this.scheduleElectionUseCase = scheduleElectionUseCase;
  }

  @RabbitListener(queues = RabbitConfig.ELECCION_PROGRAMADA_QUEUE)
  public void handle(EleccionProgramadaEvent event) {
    LOGGER.info("Event received type={} event={}", event.type(), event.eventId());
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    ElectionData election = new ElectionData(
        event.electionId(), event.code(), event.name(),
        event.voterRegistrationDeadline(), event.startDate(), ElectionState.PROGRAMADA);
    scheduleElectionUseCase.execute(new ScheduleElectionCommand(event.eventId(), election));
  }
}

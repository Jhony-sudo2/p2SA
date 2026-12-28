package com.sa.votacion.feat.scheduleelection.events;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.feat.scheduleelection.application.ScheduleElectionCommand;
import com.sa.votacion.feat.scheduleelection.application.ScheduleElectionUseCase;
import com.sa.votacion.shared.configs.RabbitConfig;
import java.util.List;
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
        event.startDate(), event.endDate(), ElectionState.PROGRAMADA);
    List<CandidacyData> candidacies = event.candidacies().stream()
        .map(candidacy -> toData(event.electionId(), candidacy))
        .toList();
    scheduleElectionUseCase.execute(
        new ScheduleElectionCommand(event.eventId(), election, candidacies));
  }

  private CandidacyData toData(
      Long electionId, EleccionProgramadaEvent.BallotCandidacy candidacy) {
    return new CandidacyData(
        candidacy.id(), electionId, candidacy.partyCode(), candidacy.candidateCui(),
        candidacy.publicOffice(), candidacy.municipalityCode(), candidacy.departmentCode(),
        candidacy.photoFileId());
  }
}

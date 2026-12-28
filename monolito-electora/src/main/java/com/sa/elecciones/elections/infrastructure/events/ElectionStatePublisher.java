package com.sa.elecciones.elections.infrastructure.events;

import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.features.changeelectionstate.application.BallotCandidacyData;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IElectionStateNotificationPort;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adaptador del puerto. El cambio de estado todavía no está confirmado en este momento, así que solo
 * avisa dentro del monolito; {@link ElectionEventsPublisher} lo envía a RabbitMQ después del commit.
 */
@Component
public class ElectionStatePublisher implements IElectionStateNotificationPort {
  private final ApplicationEventPublisher applicationEventPublisher;

  public ElectionStatePublisher(ApplicationEventPublisher applicationEventPublisher) {
    this.applicationEventPublisher = applicationEventPublisher;
  }

  @Override
  public void electionScheduled(
      ElectionData election, List<BallotCandidacyData> candidacies, OffsetDateTime evaluationDate) {
    applicationEventPublisher.publishEvent(new EleccionProgramadaEvent(
        UUID.randomUUID(),
        EleccionProgramadaEvent.TYPE,
        EleccionProgramadaEvent.VERSION,
        OffsetDateTime.now(),
        election.id(),
        election.code(),
        election.name(),
        election.voterRegistrationDeadline(),
        election.startDate(),
        election.endDate(),
        evaluationDate,
        candidacies));
  }

  @Override
  public void electionOpened(Long electionId, OffsetDateTime evaluationDate) {
    applicationEventPublisher.publishEvent(new EleccionAbiertaEvent(
        UUID.randomUUID(),
        EleccionAbiertaEvent.TYPE,
        EleccionAbiertaEvent.VERSION,
        OffsetDateTime.now(),
        electionId,
        evaluationDate));
  }

  @Override
  public void electionClosed(Long electionId, OffsetDateTime evaluationDate) {
    applicationEventPublisher.publishEvent(new EleccionCerradaEvent(
        UUID.randomUUID(),
        EleccionCerradaEvent.TYPE,
        EleccionCerradaEvent.VERSION,
        OffsetDateTime.now(),
        electionId,
        evaluationDate));
  }
}

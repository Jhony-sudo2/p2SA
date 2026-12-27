package com.sa.votacion.infrastructure.events;

import com.sa.votacion.feat.publishfinalresults.application.port.out.IFinalResultsNotificationPort;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adaptador del puerto. La publicación todavía no está confirmada en este momento, así que solo avisa
 * dentro del servicio; {@link ResultadosDefinitivosPublicadosPublisher} la envía a RabbitMQ después
 * del commit.
 */
@Component
public class FinalResultsPublisher implements IFinalResultsNotificationPort {
  private final ApplicationEventPublisher applicationEventPublisher;

  public FinalResultsPublisher(ApplicationEventPublisher applicationEventPublisher) {
    this.applicationEventPublisher = applicationEventPublisher;
  }

  @Override
  public void finalResultsPublished(
      Long electionId, Long publishedByUserId, OffsetDateTime publicationDate) {
    applicationEventPublisher.publishEvent(new ResultadosDefinitivosPublicadosEvent(
        UUID.randomUUID(),
        ResultadosDefinitivosPublicadosEvent.TYPE,
        ResultadosDefinitivosPublicadosEvent.VERSION,
        OffsetDateTime.now(),
        electionId,
        publishedByUserId,
        publicationDate));
  }
}

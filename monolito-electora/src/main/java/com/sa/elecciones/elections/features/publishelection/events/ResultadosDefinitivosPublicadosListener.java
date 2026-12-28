package com.sa.elecciones.elections.features.publishelection.events;

import com.sa.elecciones.elections.features.publishelection.application.PublishElectionCommand;
import com.sa.elecciones.elections.features.publishelection.application.PublishElectionUseCase;
import com.sa.elecciones.shared.configs.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en un comando para el caso de uso. */
@Component
public class ResultadosDefinitivosPublicadosListener {
  private static final Logger LOGGER = LoggerFactory.getLogger(ResultadosDefinitivosPublicadosListener.class);
  private static final int SUPPORTED_VERSION = 1;

  private final PublishElectionUseCase publishElectionUseCase;

  public ResultadosDefinitivosPublicadosListener(PublishElectionUseCase publishElectionUseCase) {
    this.publishElectionUseCase = publishElectionUseCase;
  }

  @RabbitListener(queues = RabbitConfig.RESULTADOS_DEFINITIVOS_QUEUE)
  public void handle(ResultadosDefinitivosPublicadosEvent event) {
    LOGGER.info("Event received type={} event={}", event.type(), event.eventId());
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    publishElectionUseCase.execute(new PublishElectionCommand(
        event.eventId(), event.electionId(), event.publishedByUserId(), event.publicationDate()));
  }
}

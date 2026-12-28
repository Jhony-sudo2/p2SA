package com.sa.votacion.feat.openelection.events;

import com.sa.votacion.feat.openelection.application.OpenElectionCommand;
import com.sa.votacion.feat.openelection.application.OpenElectionUseCase;
import com.sa.votacion.shared.configs.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en un comando para el caso de uso. */
@Component
public class EleccionAbiertaListener {
  private static final Logger LOGGER = LoggerFactory.getLogger(EleccionAbiertaListener.class);
  private static final int SUPPORTED_VERSION = 1;

  private final OpenElectionUseCase openElectionUseCase;

  public EleccionAbiertaListener(OpenElectionUseCase openElectionUseCase) {
    this.openElectionUseCase = openElectionUseCase;
  }

  @RabbitListener(queues = RabbitConfig.ELECCION_ABIERTA_QUEUE)
  public void handle(EleccionAbiertaEvent event) {
    LOGGER.info("Event received type={} event={}", event.type(), event.eventId());
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    openElectionUseCase.execute(new OpenElectionCommand(event.eventId(), event.electionId()));
  }
}

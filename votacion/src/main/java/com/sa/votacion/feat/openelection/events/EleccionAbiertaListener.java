package com.sa.votacion.feat.openelection.events;

import com.sa.votacion.feat.openelection.application.OpenElectionCommand;
import com.sa.votacion.feat.openelection.application.OpenElectionUseCase;
import com.sa.votacion.shared.configs.RabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en un comando para el caso de uso. */
@Component
public class EleccionAbiertaListener {
  private static final int SUPPORTED_VERSION = 1;

  private final OpenElectionUseCase openElectionUseCase;

  public EleccionAbiertaListener(OpenElectionUseCase openElectionUseCase) {
    this.openElectionUseCase = openElectionUseCase;
  }

  @RabbitListener(queues = RabbitConfig.ELECCION_ABIERTA_QUEUE)
  public void handle(EleccionAbiertaEvent event) {
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    openElectionUseCase.execute(new OpenElectionCommand(event.eventId(), event.electionId()));
  }
}

package com.sa.votacion.feat.closetally.events;

import com.sa.votacion.feat.closetally.application.CloseAndTallyCommand;
import com.sa.votacion.feat.closetally.application.CloseAndTallyUseCase;
import com.sa.votacion.shared.configs.RabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en un comando para el caso de uso. */
@Component
public class EleccionCerradaListener {
  private static final int SUPPORTED_VERSION = 1;

  private final CloseAndTallyUseCase closeAndTallyUseCase;

  public EleccionCerradaListener(CloseAndTallyUseCase closeAndTallyUseCase) {
    this.closeAndTallyUseCase = closeAndTallyUseCase;
  }

  @RabbitListener(queues = RabbitConfig.ELECCION_CERRADA_QUEUE)
  public void handle(EleccionCerradaEvent event) {
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    closeAndTallyUseCase.execute(new CloseAndTallyCommand(
        event.eventId(), event.electionId(), event.evaluationDate()));
  }
}

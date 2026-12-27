package com.sa.elecciones.elections.infrastructure.events;

import com.sa.elecciones.shared.configs.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Envía a RabbitMQ los cambios de estado de la elección, una vez confirmados. */
@Component
public class ElectionEventsPublisher {
  private static final Logger LOGGER = LoggerFactory.getLogger(ElectionEventsPublisher.class);

  private final RabbitTemplate rabbitTemplate;

  public ElectionEventsPublisher(RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void send(EleccionProgramadaEvent event) {
    send(RabbitConfig.ELECCION_PROGRAMADA_KEY, event, event.electionId());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void send(EleccionAbiertaEvent event) {
    send(RabbitConfig.ELECCION_ABIERTA_KEY, event, event.electionId());
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void send(EleccionCerradaEvent event) {
    send(RabbitConfig.ELECCION_CERRADA_KEY, event, event.electionId());
  }

  private void send(String routingKey, Object event, Long electionId) {
    try {
      rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event);
    } catch (AmqpException exception) {
      // El cambio de estado ya está confirmado: un fallo al avisar no lo revierte.
      LOGGER.error("Election state changed but not announced key={} electionId={}",
          routingKey, electionId, exception);
    }
  }
}

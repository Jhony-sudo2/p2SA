package com.sa.votacion.infrastructure.events;

import com.sa.votacion.shared.configs.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ResultadosDefinitivosPublicadosPublisher {
  private static final Logger LOGGER =
      LoggerFactory.getLogger(ResultadosDefinitivosPublicadosPublisher.class);

  private final RabbitTemplate rabbitTemplate;

  public ResultadosDefinitivosPublicadosPublisher(RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void send(ResultadosDefinitivosPublicadosEvent event) {
    try {
      rabbitTemplate.convertAndSend(
          RabbitConfig.EXCHANGE, RabbitConfig.RESULTADOS_DEFINITIVOS_KEY, event);
    } catch (AmqpException exception) {
      // Los resultados ya son públicos: un fallo al avisar no los revierte.
      LOGGER.error("Final results published but not announced electionId={}",
          event.electionId(), exception);
    }
  }
}

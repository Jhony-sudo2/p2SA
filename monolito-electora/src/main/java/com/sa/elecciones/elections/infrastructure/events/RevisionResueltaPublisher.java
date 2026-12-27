package com.sa.elecciones.elections.infrastructure.events;

import com.sa.elecciones.elections.application.model.ReviewCompleted;
import com.sa.elecciones.shared.configs.RabbitConfig;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RevisionResueltaPublisher {
  private static final Logger LOGGER = LoggerFactory.getLogger(RevisionResueltaPublisher.class);

  private final RabbitTemplate rabbitTemplate;

  public RevisionResueltaPublisher(RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void send(ReviewCompletionEvent completionEvent) {
    ReviewCompleted review = completionEvent.reviewCompleted();
    RevisionResueltaEvent event = new RevisionResueltaEvent(
        UUID.randomUUID(),
        RevisionResueltaEvent.TYPE,
        RevisionResueltaEvent.VERSION,
        OffsetDateTime.now(),
        review.recipientUserId(),
        review.itemType(),
        review.itemId(),
        review.state().name(),
        review.reason());
    try {
      rabbitTemplate.convertAndSend(
          RabbitConfig.EXCHANGE, RabbitConfig.REVISION_RESUELTA_KEY, event);
    } catch (AmqpException exception) {
      // La revisión ya está confirmada: un fallo al avisar no la revierte.
      LOGGER.error("Review confirmed but not announced itemType={} itemId={}",
          review.itemType(), review.itemId(), exception);
    }
  }
}

package com.sa.elecciones.elections.infrastructure.events;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.sa.elecciones.elections.application.model.ReviewCompleted;
import com.sa.elecciones.elections.application.port.out.IReviewCompletionPort;
import com.sa.elecciones.elections.domain.PoliticalState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

/** Usa transacciones de Spring sin base de datos: basta para saber cuándo se publica. */
class RevisionResueltaPublisherTest {
  private static final ReviewCompleted REVIEW = new ReviewCompleted(
      7L, "PARTY", 10L, PoliticalState.RECHAZADO, "Falta el acta", "logo-1");

  private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
  private AnnotationConfigApplicationContext context;
  private IReviewCompletionPort reviewCompletionPort;
  private TransactionTemplate transaction;

  @Configuration
  @EnableTransactionManagement
  static class TransactionConfiguration {}

  @BeforeEach
  void setUp() {
    context = new AnnotationConfigApplicationContext();
    context.register(TransactionConfiguration.class, ReviewCompletionPublisher.class,
        RevisionResueltaPublisher.class);
    context.registerBean(RabbitTemplate.class, () -> rabbitTemplate);
    context.registerBean(PlatformTransactionManager.class, NoDatabaseTransactionManager::new);
    context.refresh();
    reviewCompletionPort = context.getBean(IReviewCompletionPort.class);
    transaction = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
  }

  @AfterEach
  void tearDown() {
    context.close();
  }

  @Test
  void publishesTheVersionedEventOnlyAfterTheCommit() {
    transaction.executeWithoutResult(status -> {
      reviewCompletionPort.publish(REVIEW);
      verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    });

    ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
    verify(rabbitTemplate).convertAndSend(
        eq("elecciones.exchange"), eq("revision.resuelta"), message.capture());
    RevisionResueltaEvent event = (RevisionResueltaEvent) message.getValue();
    assertNotNull(event.eventId());
    assertNotNull(event.occurredAt());
    assertEquals("RevisionResuelta", event.type());
    assertEquals(1, event.version());
    assertEquals(7L, event.recipientUserId());
    assertEquals("PARTY", event.itemType());
    assertEquals(10L, event.itemId());
    assertEquals("RECHAZADO", event.state());
    assertEquals("Falta el acta", event.reason());
  }

  @Test
  void publishesNothingWhenTheReviewIsRolledBack() {
    transaction.executeWithoutResult(status -> {
      reviewCompletionPort.publish(REVIEW);
      status.setRollbackOnly();
    });

    verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
  }

  @Test
  void aBrokerFailureDoesNotAffectTheConfirmedReview() {
    doThrow(new AmqpConnectException(new IllegalStateException("down")))
        .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

    assertDoesNotThrow(() -> transaction.executeWithoutResult(
        status -> reviewCompletionPort.publish(REVIEW)));
  }

  private static class NoDatabaseTransactionManager extends AbstractPlatformTransactionManager {
    @Override
    protected Object doGetTransaction() {
      return new Object();
    }

    @Override
    protected void doBegin(Object transactionObject, TransactionDefinition definition) {}

    @Override
    protected void doCommit(DefaultTransactionStatus status) {}

    @Override
    protected void doRollback(DefaultTransactionStatus status) {}
  }
}

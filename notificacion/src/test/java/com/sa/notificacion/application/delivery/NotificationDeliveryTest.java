package com.sa.notificacion.application.delivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sa.notificacion.application.model.NotificationContent;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.model.NotificationStatus;
import com.sa.notificacion.application.port.out.IEmailSender;
import com.sa.notificacion.application.port.out.INotificationRepository;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class NotificationDeliveryTest {
  private static final int MAX_ATTEMPTS = 5;

  private final IEmailSender emailSender = mock(IEmailSender.class);
  private final INotificationRepository repository = mock(INotificationRepository.class);
  private final NotificationDelivery delivery = new NotificationDelivery(
      emailSender, repository, MAX_ATTEMPTS, Duration.ofSeconds(30), Duration.ofMinutes(1));

  @Test
  void aRetryThatWorksLeavesTheNotificationSent() {
    delivery.deliver(notificationWithAttempts(2));

    verify(emailSender).send("ana@example.com", "Asunto", "Contenido");
    verify(repository).recordAttempt(
        eq(1L), eq(NotificationStatus.ENVIADA), eq(3), any(), isNull(), isNull());
  }

  @Test
  void theWaitDoublesAfterEachFailureUpToTheMaximum() {
    givenTheEmailFails();

    assertEquals(Duration.ofSeconds(30), waitAfterFailingWithAttempts(0));
    assertEquals(Duration.ofSeconds(60), waitAfterFailingWithAttempts(1));
    assertEquals(Duration.ofSeconds(60), waitAfterFailingWithAttempts(2));
  }

  @Test
  void theLastFailureLeavesTheNotificationFailed() {
    givenTheEmailFails();

    delivery.deliver(notificationWithAttempts(MAX_ATTEMPTS - 1));

    verify(repository).recordAttempt(eq(1L), eq(NotificationStatus.FALLIDA), eq(MAX_ATTEMPTS),
        any(), isNull(), eq("IllegalStateException"));
  }

  private void givenTheEmailFails() {
    doThrow(new IllegalStateException("smtp")).when(emailSender).send(any(), any(), any());
  }

  private Duration waitAfterFailingWithAttempts(int previousAttempts) {
    ArgumentCaptor<OffsetDateTime> attemptedAt = ArgumentCaptor.forClass(OffsetDateTime.class);
    ArgumentCaptor<OffsetDateTime> nextAttemptAt = ArgumentCaptor.forClass(OffsetDateTime.class);

    delivery.deliver(notificationWithAttempts(previousAttempts));

    verify(repository).recordAttempt(eq(1L), eq(NotificationStatus.PENDIENTE),
        eq(previousAttempts + 1), attemptedAt.capture(), nextAttemptAt.capture(), any());
    return Duration.between(attemptedAt.getValue(), nextAttemptAt.getValue());
  }

  private static NotificationRecordData notificationWithAttempts(int attempts) {
    return new NotificationRecordData(1L, 7L, "ana@example.com", "PARTY", "10", "TEMPLATE",
        new NotificationContent("Asunto", "Contenido"), NotificationStatus.PENDIENTE, attempts,
        OffsetDateTime.now(), null, null);
  }
}

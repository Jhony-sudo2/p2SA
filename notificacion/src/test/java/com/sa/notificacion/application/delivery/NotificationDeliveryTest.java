package com.sa.notificacion.application.delivery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sa.notificacion.application.port.out.IEmailSender;
import com.sa.notificacion.application.port.out.INotificationRepository;
import com.sa.notificacion.domain.Notification;
import com.sa.notificacion.domain.NotificationContent;
import com.sa.notificacion.domain.NotificationStatus;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class NotificationDeliveryTest {
  private static final int MAX_ATTEMPTS = 5;

  private final IEmailSender emailSender = mock(IEmailSender.class);
  private final INotificationRepository repository = mock(INotificationRepository.class);
  private final NotificationDelivery delivery = new NotificationDelivery(
      emailSender, repository, MAX_ATTEMPTS, Duration.ofSeconds(30), Duration.ofMinutes(1));

  @Test
  void aRetryThatWorksIsSavedAsSent() {
    Notification notification = notificationWithAttempts(2);

    delivery.deliver(notification);

    verify(emailSender).send("ana@example.com", "Asunto", "Contenido");
    verify(repository).saveAttempt(notification);
    assertEquals(NotificationStatus.ENVIADA, notification.getStatus());
    assertEquals(3, notification.getAttempts());
  }

  @Test
  void aFailureIsSavedWithItsReasonAndTheNextAttempt() {
    givenTheEmailFails();
    Notification notification = notificationWithAttempts(0);

    delivery.deliver(notification);

    verify(repository).saveAttempt(notification);
    assertEquals(NotificationStatus.PENDIENTE, notification.getStatus());
    assertEquals("IllegalStateException", notification.getFailureSummary());
    assertEquals(notification.getLastAttemptAt().plusSeconds(30), notification.getNextAttemptAt());
  }

  @Test
  void theLastFailureIsSavedAsFailed() {
    givenTheEmailFails();
    Notification notification = notificationWithAttempts(MAX_ATTEMPTS - 1);

    delivery.deliver(notification);

    verify(repository).saveAttempt(notification);
    assertEquals(NotificationStatus.FALLIDA, notification.getStatus());
    assertEquals(MAX_ATTEMPTS, notification.getAttempts());
  }

  private void givenTheEmailFails() {
    doThrow(new IllegalStateException("smtp")).when(emailSender).send(any(), any(), any());
  }

  private static Notification notificationWithAttempts(int attempts) {
    return new Notification(1L, 7L, "ana@example.com", "PARTY", "10", "TEMPLATE",
        new NotificationContent("Asunto", "Contenido"), NotificationStatus.PENDIENTE, attempts,
        OffsetDateTime.now(), null, OffsetDateTime.now(), null);
  }
}

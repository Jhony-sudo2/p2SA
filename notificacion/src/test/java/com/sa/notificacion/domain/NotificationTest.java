package com.sa.notificacion.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class NotificationTest {
  private static final OffsetDateTime NOW = OffsetDateTime.parse("2027-05-10T06:00:00Z");
  private static final RetryPolicy THREE_ATTEMPTS =
      new RetryPolicy(3, Duration.ofSeconds(30), Duration.ofMinutes(10));

  private final Notification notification = Notification.pending(7L, "ana@example.com", "PARTY", "10",
      "TEMPLATE", new NotificationContent("Asunto", "Contenido"), NOW, NOW.plusMinutes(2));

  @Test
  void startsPendingWithoutAttempts() {
    assertEquals(NotificationStatus.PENDIENTE, notification.getStatus());
    assertEquals(0, notification.getAttempts());
  }

  @Test
  void aFailureWithAttemptsLeftStaysPendingAndSchedulesTheNext() {
    notification.failed(NOW, "MailSendException", THREE_ATTEMPTS);

    assertEquals(NotificationStatus.PENDIENTE, notification.getStatus());
    assertEquals(1, notification.getAttempts());
    assertEquals(NOW.plusSeconds(30), notification.getNextAttemptAt());
    assertEquals("MailSendException", notification.getFailureSummary());
  }

  @Test
  void theLastFailureIsFinal() {
    notification.failed(NOW, "MailSendException", THREE_ATTEMPTS);
    notification.failed(NOW, "MailSendException", THREE_ATTEMPTS);
    notification.failed(NOW, "MailSendException", THREE_ATTEMPTS);

    assertEquals(NotificationStatus.FALLIDA, notification.getStatus());
    assertEquals(3, notification.getAttempts());
    assertNull(notification.getNextAttemptAt());
  }

  @Test
  void aRetryThatWorksClearsTheFailure() {
    notification.failed(NOW, "MailSendException", THREE_ATTEMPTS);
    notification.sent(NOW.plusSeconds(30));

    assertEquals(NotificationStatus.ENVIADA, notification.getStatus());
    assertEquals(2, notification.getAttempts());
    assertNull(notification.getNextAttemptAt());
    assertNull(notification.getFailureSummary());
  }

  @Test
  void aSentNotificationAcceptsNoMoreAttempts() {
    notification.sent(NOW);

    assertThrows(IllegalStateException.class, () -> notification.sent(NOW));
    assertThrows(IllegalStateException.class,
        () -> notification.failed(NOW, "MailSendException", THREE_ATTEMPTS));
    assertEquals(1, notification.getAttempts());
  }

  @Test
  void theWaitDoublesUpToTheMaximum() {
    RetryPolicy policy = new RetryPolicy(5, Duration.ofSeconds(30), Duration.ofMinutes(1));

    assertEquals(Duration.ofSeconds(30), policy.waitAfter(1));
    assertEquals(Duration.ofSeconds(60), policy.waitAfter(2));
    assertEquals(Duration.ofSeconds(60), policy.waitAfter(3));
  }
}

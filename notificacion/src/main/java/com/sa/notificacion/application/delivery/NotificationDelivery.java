package com.sa.notificacion.application.delivery;

import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.model.NotificationStatus;
import com.sa.notificacion.application.port.out.IEmailSender;
import com.sa.notificacion.application.port.out.INotificationRepository;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Hace un intento de envío y guarda su resultado. Lo usan el primer envío y los reintentos. */
@Component
public class NotificationDelivery {
  private static final Logger LOGGER = LoggerFactory.getLogger(NotificationDelivery.class);

  private final IEmailSender emailSender;
  private final INotificationRepository notificationRepository;
  private final int maxAttempts;
  private final Duration initialInterval;
  private final Duration maxInterval;

  public NotificationDelivery(
      IEmailSender emailSender,
      INotificationRepository notificationRepository,
      @Value("${notifications.retry.max-attempts}") int maxAttempts,
      @Value("${notifications.retry.initial-interval}") Duration initialInterval,
      @Value("${notifications.retry.max-interval}") Duration maxInterval) {
    this.emailSender = emailSender;
    this.notificationRepository = notificationRepository;
    this.maxAttempts = maxAttempts;
    this.initialInterval = initialInterval;
    this.maxInterval = maxInterval;
  }

  public void deliver(NotificationRecordData notification) {
    int attempts = notification.attempts() + 1;
    try {
      emailSender.send(
          notification.recipientEmail(),
          notification.content().subject(),
          notification.content().body());
    } catch (RuntimeException exception) {
      recordFailure(notification, attempts, exception);
      return;
    }
    notificationRepository.recordAttempt(
        notification.id(), NotificationStatus.ENVIADA, attempts, now(), null, null);
  }

  private void recordFailure(
      NotificationRecordData notification, int attempts, RuntimeException exception) {
    String failureSummary = exception.getClass().getSimpleName();
    LOGGER.warn("Notification {} failed on attempt {} of {} with {}",
        notification.id(), attempts, maxAttempts, failureSummary);

    OffsetDateTime attemptedAt = now();
    if (attempts >= maxAttempts) {
      notificationRepository.recordAttempt(notification.id(), NotificationStatus.FALLIDA,
          attempts, attemptedAt, null, failureSummary);
      return;
    }
    OffsetDateTime nextAttemptAt = attemptedAt.plus(waitAfter(attempts));
    notificationRepository.recordAttempt(notification.id(), NotificationStatus.PENDIENTE,
        attempts, attemptedAt, nextAttemptAt, failureSummary);
  }

  /** La espera se duplica después de cada intento, hasta el máximo configurado. */
  private Duration waitAfter(int attempts) {
    Duration wait = initialInterval;
    for (int attempt = 1; attempt < attempts; attempt++) {
      wait = wait.multipliedBy(2);
      if (wait.compareTo(maxInterval) >= 0) {
        return maxInterval;
      }
    }
    return wait;
  }

  private OffsetDateTime now() {
    return OffsetDateTime.now(ZoneOffset.UTC);
  }
}

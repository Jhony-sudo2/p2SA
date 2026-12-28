package com.sa.notificacion.application.delivery;

import com.sa.notificacion.application.port.out.IEmailSender;
import com.sa.notificacion.application.port.out.INotificationRepository;
import com.sa.notificacion.domain.Notification;
import com.sa.notificacion.domain.RetryPolicy;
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
  private final RetryPolicy retryPolicy;

  public NotificationDelivery(
      IEmailSender emailSender,
      INotificationRepository notificationRepository,
      @Value("${notifications.retry.max-attempts}") int maxAttempts,
      @Value("${notifications.retry.initial-interval}") Duration initialInterval,
      @Value("${notifications.retry.max-interval}") Duration maxInterval) {
    this.emailSender = emailSender;
    this.notificationRepository = notificationRepository;
    this.retryPolicy = new RetryPolicy(maxAttempts, initialInterval, maxInterval);
  }

  public void deliver(Notification notification) {
    try {
      emailSender.send(
          notification.getRecipientEmail(),
          notification.getContent().subject(),
          notification.getContent().body());
    } catch (RuntimeException exception) {
      recordFailure(notification, exception);
      return;
    }
    notification.sent(now());
    notificationRepository.saveAttempt(notification);
  }

  private void recordFailure(Notification notification, RuntimeException exception) {
    String failureSummary = exception.getClass().getSimpleName();
    notification.failed(now(), failureSummary, retryPolicy);
    LOGGER.warn("Notification {} failed on attempt {} of {} with {}",
        notification.getId(), notification.getAttempts(), retryPolicy.maxAttempts(), failureSummary);
    notificationRepository.saveAttempt(notification);
  }

  private OffsetDateTime now() {
    return OffsetDateTime.now(ZoneOffset.UTC);
  }
}

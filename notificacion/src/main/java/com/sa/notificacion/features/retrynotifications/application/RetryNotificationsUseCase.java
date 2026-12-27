package com.sa.notificacion.features.retrynotifications.application;

import com.sa.notificacion.application.delivery.NotificationDelivery;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.port.out.INotificationRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RetryNotificationsUseCase {
  private static final Logger LOGGER = LoggerFactory.getLogger(RetryNotificationsUseCase.class);
  private static final int BATCH_SIZE = 50;

  private final INotificationRepository notificationRepository;
  private final NotificationDelivery notificationDelivery;

  public RetryNotificationsUseCase(
      INotificationRepository notificationRepository, NotificationDelivery notificationDelivery) {
    this.notificationRepository = notificationRepository;
    this.notificationDelivery = notificationDelivery;
  }

  public void execute() {
    OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
    List<NotificationRecordData> pendingNotifications =
        notificationRepository.findPendingToRetry(now, BATCH_SIZE);
    for (NotificationRecordData notification : pendingNotifications) {
      try {
        notificationDelivery.deliver(notification);
      } catch (RuntimeException exception) {
        // Un problema con una notificación no debe impedir el reintento de las demás.
        LOGGER.error("Could not record the retry of notification {}", notification.id(), exception);
      }
    }
  }
}

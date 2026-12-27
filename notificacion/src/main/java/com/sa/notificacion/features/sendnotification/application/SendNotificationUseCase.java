package com.sa.notificacion.features.sendnotification.application;

import com.sa.notificacion.application.api.INotificationService;
import com.sa.notificacion.application.api.NotificationRequest;
import com.sa.notificacion.application.delivery.NotificationDelivery;
import com.sa.notificacion.application.model.NewNotificationData;
import com.sa.notificacion.application.model.NotificationContent;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.port.out.INotificationRepository;
import com.sa.notificacion.features.sendnotification.application.port.out.IRecipientDirectory;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SendNotificationUseCase implements INotificationService {
  private static final Logger LOGGER = LoggerFactory.getLogger(SendNotificationUseCase.class);
  /** Si el servicio se cae durante el primer envío, los reintentos lo retoman pasado este tiempo. */
  private static final Duration FIRST_ATTEMPT_TIMEOUT = Duration.ofMinutes(2);

  private final IRecipientDirectory recipientDirectory;
  private final INotificationRepository notificationRepository;
  private final NotificationDelivery notificationDelivery;

  public SendNotificationUseCase(
      IRecipientDirectory recipientDirectory,
      INotificationRepository notificationRepository,
      NotificationDelivery notificationDelivery) {
    this.recipientDirectory = recipientDirectory;
    this.notificationRepository = notificationRepository;
    this.notificationDelivery = notificationDelivery;
  }

  @Override
  public void send(NotificationRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Notification request is required");
    }
    if (request.eventId() == null) {
      throw new IllegalArgumentException("Notification event ID is required");
    }
    if (request.recipientUserId() == null) {
      throw new IllegalArgumentException("Notification recipient user ID is required");
    }
    NotificationContent content = NotificationTemplateRenderer.render(request);
    String recipientEmail = recipientDirectory.findEmailByUserId(request.recipientUserId());
    Map<String, String> parameters = request.parameters();
    String relatedType = parameters.getOrDefault("itemType", request.template());
    String relatedId = parameters.get("itemId");
    if (relatedId == null) {
      relatedId = parameters.get("registrationId");
    }
    if (relatedId == null || relatedId.isBlank()) {
      throw new IllegalArgumentException("Notification transaction identifier is required");
    }
    Optional<NotificationRecordData> notification = notificationRepository.createPending(
        new NewNotificationData(
            request.eventId(),
            request.recipientUserId(),
            recipientEmail,
            relatedType,
            relatedId,
            request.template(),
            content,
            OffsetDateTime.now(ZoneOffset.UTC).plus(FIRST_ATTEMPT_TIMEOUT)));
    if (notification.isEmpty()) {
      LOGGER.info("Duplicate event ignored event={}", request.eventId());
      return;
    }
    notificationDelivery.deliver(notification.get());
  }
}

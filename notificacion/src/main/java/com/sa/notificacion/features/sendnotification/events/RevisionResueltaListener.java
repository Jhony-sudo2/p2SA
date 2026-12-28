package com.sa.notificacion.features.sendnotification.events;

import com.sa.notificacion.application.api.INotificationService;
import com.sa.notificacion.application.api.NotificationRequest;
import com.sa.notificacion.shared.configs.RabbitConfig;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en una solicitud para el caso de uso. */
@Component
public class RevisionResueltaListener {
  private static final Logger LOGGER = LoggerFactory.getLogger(RevisionResueltaListener.class);
  private static final String TEMPLATE = "ELECTION_REVIEW_COMPLETED";
  private static final int SUPPORTED_VERSION = 1;

  private final INotificationService notificationService;

  public RevisionResueltaListener(INotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @RabbitListener(queues = RabbitConfig.REVISION_RESUELTA_QUEUE)
  public void handle(RevisionResueltaEvent event) {
    LOGGER.info("Event received type={} event={}", event.type(), event.eventId());
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    Map<String, String> parameters = new HashMap<>();
    parameters.put("itemType", event.itemType());
    parameters.put("itemId", String.valueOf(event.itemId()));
    parameters.put("state", event.state());
    // Una aprobación puede no llevar motivo.
    if (event.reason() != null) {
      parameters.put("reason", event.reason());
    }
    notificationService.send(new NotificationRequest(
        event.eventId(), event.recipientUserId(), TEMPLATE, parameters));
  }
}

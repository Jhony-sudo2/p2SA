package com.sa.notificacion.features.sendnotification.events;

import com.sa.notificacion.application.api.INotificationService;
import com.sa.notificacion.application.api.NotificationRequest;
import com.sa.notificacion.shared.configs.RabbitConfig;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Adaptador de entrada: convierte el evento en una solicitud para el caso de uso. */
@Component
public class EmpadronamientoConfirmadoListener {
  private static final String TEMPLATE = "ELECTORAL_REGISTRATION_CONFIRMED";
  private static final int SUPPORTED_VERSION = 1;
  private static final ZoneId ZONA = ZoneId.of("America/Guatemala");
  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private final INotificationService notificationService;

  public EmpadronamientoConfirmadoListener(INotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @RabbitListener(queues = RabbitConfig.EMPADRONAMIENTO_CONFIRMADO_QUEUE)
  public void handle(EmpadronamientoConfirmadoEvent event) {
    if (event.version() != SUPPORTED_VERSION) {
      throw new IllegalArgumentException("Unsupported event version: " + event.version());
    }
    notificationService.send(new NotificationRequest(
        event.eventId(),
        event.userId(),
        TEMPLATE,
        Map.of(
            "registrationId", String.valueOf(event.registrationId()),
            "electionId", String.valueOf(event.electionId()),
            "pollingStationCode", event.pollingStationCode(),
            "electoralTableCode", event.electoralTableCode(),
            "registeredAt", event.registeredAt().atZoneSameInstant(ZONA).format(DATE))));
  }
}

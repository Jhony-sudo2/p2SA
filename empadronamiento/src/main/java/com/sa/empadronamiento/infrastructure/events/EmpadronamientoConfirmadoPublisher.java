package com.sa.empadronamiento.infrastructure.events;

import com.sa.empadronamiento.application.model.ElectoralRegistrationCompletedData;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralNotificationPort;
import com.sa.empadronamiento.shared.configs.RabbitConfig;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class EmpadronamientoConfirmadoPublisher implements IRegisterElectoralNotificationPort {
  private final RabbitTemplate rabbitTemplate;

  public EmpadronamientoConfirmadoPublisher(RabbitTemplate rabbitTemplate) {
    this.rabbitTemplate = rabbitTemplate;
  }

  @Override
  public void publish(ElectoralRegistrationCompletedData registration) {
    rabbitTemplate.convertAndSend(
        RabbitConfig.EXCHANGE,
        RabbitConfig.EMPADRONAMIENTO_CONFIRMADO_KEY,
        new EmpadronamientoConfirmadoEvent(
            UUID.randomUUID(),
            EmpadronamientoConfirmadoEvent.TYPE,
            EmpadronamientoConfirmadoEvent.VERSION,
            OffsetDateTime.now(),
            registration.registrationId(),
            registration.electionId(),
            registration.recipientUserId(),
            registration.pollingStationCode(),
            registration.electoralTableCode(),
            registration.registeredAt()));
  }
}

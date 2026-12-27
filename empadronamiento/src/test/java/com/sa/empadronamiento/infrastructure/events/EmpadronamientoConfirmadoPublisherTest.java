package com.sa.empadronamiento.infrastructure.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sa.empadronamiento.application.model.ElectoralRegistrationCompletedData;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class EmpadronamientoConfirmadoPublisherTest {
  @Test
  void publishesTheVersionedEvent() {
    RabbitTemplate template = mock(RabbitTemplate.class);
    OffsetDateTime registeredAt = OffsetDateTime.parse("2027-05-10T00:00:00-06:00");

    new EmpadronamientoConfirmadoPublisher(template).publish(new ElectoralRegistrationCompletedData(
        91L, 1L, 7L, "0101", "CENTRO-1", "MESA-1", registeredAt));

    ArgumentCaptor<Object> sent = ArgumentCaptor.forClass(Object.class);
    verify(template).convertAndSend(
        eq("elecciones.exchange"), eq("empadronamiento.confirmado"), sent.capture());
    EmpadronamientoConfirmadoEvent event = (EmpadronamientoConfirmadoEvent) sent.getValue();
    assertNotNull(event.eventId());
    assertNotNull(event.occurredAt());
    assertEquals("EmpadronamientoConfirmado", event.type());
    assertEquals(1, event.version());
    assertEquals(91L, event.registrationId());
    assertEquals(7L, event.userId());
    assertEquals("CENTRO-1", event.pollingStationCode());
    assertEquals("MESA-1", event.electoralTableCode());
    assertEquals(registeredAt, event.registeredAt());
  }
}

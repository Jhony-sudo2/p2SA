package com.sa.empadronamiento.feat.scheduleelection.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.domain.ElectionState;
import com.sa.empadronamiento.feat.scheduleelection.application.ScheduleElectionCommand;
import com.sa.empadronamiento.feat.scheduleelection.application.ScheduleElectionUseCase;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

class EleccionProgramadaListenerTest {
  private static final String EVENT_ID = "7d3c1f0e-5a53-4a8c-9a55-0c1f6f0f2b11";

  private final ScheduleElectionUseCase useCase = mock(ScheduleElectionUseCase.class);
  private final EleccionProgramadaListener listener = new EleccionProgramadaListener(useCase);

  @Test
  void convertsTheMonolithEventIgnoringTheFieldsThisServiceDoesNotUse() {
    listener.handle(readEvent(1));

    ArgumentCaptor<ScheduleElectionCommand> received =
        ArgumentCaptor.forClass(ScheduleElectionCommand.class);
    verify(useCase).execute(received.capture());
    assertEquals(UUID.fromString(EVENT_ID), received.getValue().eventId());
    ElectionData election = received.getValue().election();
    assertEquals(1L, election.id());
    assertEquals("ELECCION-2027", election.code());
    assertEquals("Eleccion 2027", election.name());
    assertEquals(OffsetDateTime.parse("2027-06-01T05:59:59Z").toInstant(),
        election.voterRegistrationDeadline().toInstant());
    assertEquals(OffsetDateTime.parse("2027-06-20T13:00:00Z").toInstant(),
        election.startDate().toInstant());
    assertEquals(ElectionState.PROGRAMADA, election.state());
  }

  @Test
  void rejectsAnUnsupportedVersion() {
    EleccionProgramadaEvent event = readEvent(2);

    assertThrows(IllegalArgumentException.class, () -> listener.handle(event));
    verifyNoInteractions(useCase);
  }

  /** Convierte el JSON con el mismo conversor que usa la aplicación. */
  private EleccionProgramadaEvent readEvent(int version) {
    String json = """
        {
          "eventId": "%s",
          "type": "EleccionProgramada",
          "version": %d,
          "occurredAt": "2027-05-01T12:00:00Z",
          "electionId": 1,
          "code": "ELECCION-2027",
          "name": "Eleccion 2027",
          "voterRegistrationDeadline": "2027-06-01T05:59:59Z",
          "startDate": "2027-06-20T13:00:00Z",
          "endDate": "2027-06-21T00:00:00Z",
          "evaluationDate": "2027-05-01T12:00:00Z",
          "candidacies": []
        }
        """.formatted(EVENT_ID, version);
    MessageProperties properties = new MessageProperties();
    properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
    properties.setInferredArgumentType(EleccionProgramadaEvent.class);
    Message message = new Message(json.getBytes(StandardCharsets.UTF_8), properties);
    return (EleccionProgramadaEvent) new JacksonJsonMessageConverter().fromMessage(message);
  }
}

package com.sa.notificacion.features.sendnotification.events;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sa.notificacion.application.delivery.NotificationDelivery;
import com.sa.notificacion.application.model.NewNotificationData;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.model.NotificationStatus;
import com.sa.notificacion.application.port.out.IEmailSender;
import com.sa.notificacion.application.port.out.INotificationRepository;
import com.sa.notificacion.features.sendnotification.application.SendNotificationUseCase;
import com.sa.notificacion.features.sendnotification.application.port.out.IRecipientDirectory;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmpadronamientoConfirmadoListenerTest {
  private final IRecipientDirectory recipients = mock(IRecipientDirectory.class);
  private final IEmailSender emails = mock(IEmailSender.class);
  private final INotificationRepository repository = mock(INotificationRepository.class);
  private final EmpadronamientoConfirmadoListener listener = new EmpadronamientoConfirmadoListener(
      new SendNotificationUseCase(recipients, repository, new NotificationDelivery(
          emails, repository, 5, Duration.ofSeconds(30), Duration.ofMinutes(10))));

  @BeforeEach
  void setUp() {
    Set<UUID> processed = new HashSet<>();
    when(recipients.findEmailByUserId(7L)).thenReturn("ana@example.com");
    when(repository.createPending(any())).thenAnswer(call -> {
      NewNotificationData notification = call.getArgument(0);
      if (!processed.add(notification.eventId())) {
        return Optional.empty();
      }
      return Optional.of(new NotificationRecordData(1L, 7L, notification.recipientEmail(),
          notification.relatedType(), notification.relatedId(), notification.template(),
          notification.content(), NotificationStatus.PENDIENTE, 0, OffsetDateTime.now(), null, null));
    });
  }

  @Test
  void emailsTheAssignedStationAndTable() {
    listener.handle(event(UUID.randomUUID(), 1));

    verify(emails).send(eq("ana@example.com"), any(), argThat(body -> body.contains("CENTRO-1")
        && body.contains("MESA-1") && body.contains("10/05/2027")));
    verify(repository).recordAttempt(eq(1L), eq(NotificationStatus.ENVIADA), eq(1), any(), any(), any());
  }

  @Test
  void aDuplicatedEventSendsNoSecondEmail() {
    EmpadronamientoConfirmadoEvent event = event(UUID.randomUUID(), 1);

    listener.handle(event);
    listener.handle(event);

    verify(emails, times(1)).send(any(), any(), any());
    verify(repository, times(1)).recordAttempt(any(), any(), anyInt(), any(), any(), any());
  }

  @Test
  void rejectsVersionsItDoesNotKnow() {
    assertThrows(IllegalArgumentException.class, () -> listener.handle(event(UUID.randomUUID(), 2)));

    verifyNoInteractions(emails, repository);
  }

  private static EmpadronamientoConfirmadoEvent event(UUID id, int version) {
    return new EmpadronamientoConfirmadoEvent(id, "EmpadronamientoConfirmado", version,
        OffsetDateTime.now(), 91L, 1L, 7L, "CENTRO-1", "MESA-1",
        OffsetDateTime.parse("2027-05-10T06:00:00Z"));
  }
}

package com.sa.notificacion.features.sendnotification.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.sa.notificacion.application.api.INotificationService;
import com.sa.notificacion.application.api.NotificationRequest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RevisionResueltaListenerTest {
  private static final UUID EVENT_ID = UUID.randomUUID();

  private final INotificationService notificationService = mock(INotificationService.class);
  private final RevisionResueltaListener listener = new RevisionResueltaListener(notificationService);

  @Test
  void requestsTheReviewNotificationWithItsReason() {
    listener.handle(event(1, "RECHAZADO", "Falta el acta"));

    NotificationRequest request = capturedRequest();
    assertEquals(EVENT_ID, request.eventId());
    assertEquals(7L, request.recipientUserId());
    assertEquals("PARTY", request.parameters().get("itemType"));
    assertEquals("10", request.parameters().get("itemId"));
    assertEquals("RECHAZADO", request.parameters().get("state"));
    assertEquals("Falta el acta", request.parameters().get("reason"));
  }

  @Test
  void acceptsAnApprovalWithoutReason() {
    listener.handle(event(1, "APROBADO", null));

    assertFalse(capturedRequest().parameters().containsKey("reason"));
  }

  @Test
  void rejectsVersionsItDoesNotKnow() {
    assertThrows(IllegalArgumentException.class, () -> listener.handle(event(2, "APROBADO", null)));

    verifyNoInteractions(notificationService);
  }

  private NotificationRequest capturedRequest() {
    ArgumentCaptor<NotificationRequest> request = ArgumentCaptor.forClass(NotificationRequest.class);
    verify(notificationService).send(request.capture());
    return request.getValue();
  }

  private static RevisionResueltaEvent event(int version, String state, String reason) {
    return new RevisionResueltaEvent(EVENT_ID, "RevisionResuelta", version, OffsetDateTime.now(),
        7L, "PARTY", 10L, state, reason);
  }
}

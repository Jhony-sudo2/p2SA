package com.sa.notificacion.application.port.out;

import com.sa.notificacion.application.model.NotificationLogPage;
import com.sa.notificacion.domain.Notification;
import com.sa.notificacion.domain.NotificationStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface INotificationRepository {
  /**
   * Registra el evento como procesado junto con su notificación.
   *
   * @return vacío si el evento ya se había procesado; en ese caso no crea nada.
   */
  Optional<Notification> createPending(UUID eventId, Notification notification);

  /** Guarda el estado y los intentos de una notificación que ya existe. */
  void saveAttempt(Notification notification);

  /** Notificaciones pendientes cuyo siguiente intento ya corresponde. */
  List<Notification> findPendingToRetry(OffsetDateTime now, int limit);

  NotificationLogPage search(NotificationStatus status, String recipientEmail, int page, int size);
}

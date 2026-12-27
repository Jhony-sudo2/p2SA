package com.sa.notificacion.application.port.out;

import com.sa.notificacion.application.model.NewNotificationData;
import com.sa.notificacion.application.model.NotificationLogPage;
import com.sa.notificacion.application.model.NotificationRecordData;
import com.sa.notificacion.application.model.NotificationStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface INotificationRepository {
  /**
   * Registra el evento como procesado junto con su notificación.
   *
   * @return vacío si el evento ya se había procesado; en ese caso no crea nada.
   */
  Optional<NotificationRecordData> createPending(NewNotificationData notification);

  /** {@code nextAttemptAt} es nulo cuando ya no habrá más intentos. */
  NotificationRecordData recordAttempt(
      Long notificationId,
      NotificationStatus status,
      int attempts,
      OffsetDateTime attemptedAt,
      OffsetDateTime nextAttemptAt,
      String failureSummary);

  /** Notificaciones pendientes cuyo siguiente intento ya corresponde. */
  List<NotificationRecordData> findPendingToRetry(OffsetDateTime now, int limit);

  NotificationLogPage search(NotificationStatus status, String recipientEmail, int page, int size);
}

package com.sa.notificacion.domain;

import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Un correo por enviar, con su estado y sus intentos. ENVIADA y FALLIDA son finales. */
@Getter
@AllArgsConstructor
public class Notification {
  private final Long id;
  private final Long recipientUserId;
  private final String recipientEmail;
  private final String relatedType;
  private final String relatedId;
  private final String template;
  private final NotificationContent content;
  private NotificationStatus status;
  private int attempts;
  private final OffsetDateTime createdAt;
  private OffsetDateTime lastAttemptAt;
  /** Es nulo cuando ya no habrá más intentos. */
  private OffsetDateTime nextAttemptAt;
  private String failureSummary;

  public static Notification pending(
      Long recipientUserId,
      String recipientEmail,
      String relatedType,
      String relatedId,
      String template,
      NotificationContent content,
      OffsetDateTime createdAt,
      OffsetDateTime nextAttemptAt) {
    return new Notification(null, recipientUserId, recipientEmail, relatedType, relatedId, template,
        content, NotificationStatus.PENDIENTE, 0, createdAt, null, nextAttemptAt, null);
  }

  public void sent(OffsetDateTime attemptedAt) {
    registerAttempt(attemptedAt);
    status = NotificationStatus.ENVIADA;
    nextAttemptAt = null;
    failureSummary = null;
  }

  /** Sigue PENDIENTE mientras queden intentos; después del último queda FALLIDA. */
  public void failed(OffsetDateTime attemptedAt, String reason, RetryPolicy retryPolicy) {
    registerAttempt(attemptedAt);
    failureSummary = reason;
    if (retryPolicy.allowsAnotherAttempt(attempts)) {
      nextAttemptAt = attemptedAt.plus(retryPolicy.waitAfter(attempts));
    } else {
      status = NotificationStatus.FALLIDA;
      nextAttemptAt = null;
    }
  }

  private void registerAttempt(OffsetDateTime attemptedAt) {
    if (status != NotificationStatus.PENDIENTE) {
      throw new IllegalStateException("Only a pending notification can be attempted");
    }
    attempts++;
    lastAttemptAt = attemptedAt;
  }
}

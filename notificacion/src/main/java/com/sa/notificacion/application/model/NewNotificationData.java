package com.sa.notificacion.application.model;

import java.time.OffsetDateTime;
import java.util.UUID;

public record NewNotificationData(
    UUID eventId,
    Long recipientUserId,
    String recipientEmail,
    String relatedType,
    String relatedId,
    String template,
    NotificationContent content,
    OffsetDateTime nextAttemptAt) {}

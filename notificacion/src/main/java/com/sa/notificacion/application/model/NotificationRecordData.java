package com.sa.notificacion.application.model;

import com.sa.notificacion.domain.NotificationContent;
import com.sa.notificacion.domain.NotificationStatus;
import java.time.OffsetDateTime;

public record NotificationRecordData(
    Long id,
    Long recipientUserId,
    String recipientEmail,
    String relatedType,
    String relatedId,
    String template,
    NotificationContent content,
    NotificationStatus status,
    int attempts,
    OffsetDateTime createdAt,
    OffsetDateTime lastAttemptAt,
    String failureSummary) {}

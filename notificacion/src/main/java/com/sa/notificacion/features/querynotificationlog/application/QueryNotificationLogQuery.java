package com.sa.notificacion.features.querynotificationlog.application;

import com.sa.notificacion.application.model.NotificationStatus;

public record QueryNotificationLogQuery(
    NotificationStatus status, String recipientEmail, int page, int size) {}

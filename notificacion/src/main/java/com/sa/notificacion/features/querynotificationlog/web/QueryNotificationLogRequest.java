package com.sa.notificacion.features.querynotificationlog.web;

import com.sa.notificacion.application.model.NotificationStatus;

public record QueryNotificationLogRequest(
    NotificationStatus status, String recipientEmail, int page, int size) {}

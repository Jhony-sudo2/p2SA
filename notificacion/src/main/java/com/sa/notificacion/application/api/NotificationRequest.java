package com.sa.notificacion.application.api;

import java.util.Map;
import java.util.UUID;

public record NotificationRequest(
    UUID eventId, Long recipientUserId, String template, Map<String, String> parameters) {
  public NotificationRequest {
    parameters = Map.copyOf(parameters);
  }
}

package com.sa.notificacion.features.sendnotification.application.port.out;

public interface IEmailSender {
  void send(String recipient, String subject, String body);
}

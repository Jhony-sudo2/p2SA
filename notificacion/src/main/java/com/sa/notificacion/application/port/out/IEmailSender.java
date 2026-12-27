package com.sa.notificacion.application.port.out;

public interface IEmailSender {
  void send(String recipient, String subject, String body);
}

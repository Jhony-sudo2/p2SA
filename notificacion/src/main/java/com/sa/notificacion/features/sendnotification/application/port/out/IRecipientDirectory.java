package com.sa.notificacion.features.sendnotification.application.port.out;

public interface IRecipientDirectory {
  String findEmailByUserId(Long userId);
}

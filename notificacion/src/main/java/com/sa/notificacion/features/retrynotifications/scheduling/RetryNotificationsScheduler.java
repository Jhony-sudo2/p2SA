package com.sa.notificacion.features.retrynotifications.scheduling;

import com.sa.notificacion.features.retrynotifications.application.RetryNotificationsUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RetryNotificationsScheduler {
  private final RetryNotificationsUseCase retryNotificationsUseCase;

  public RetryNotificationsScheduler(RetryNotificationsUseCase retryNotificationsUseCase) {
    this.retryNotificationsUseCase = retryNotificationsUseCase;
  }

  @Scheduled(
      initialDelayString = "${notifications.retry.check-interval}",
      fixedDelayString = "${notifications.retry.check-interval}")
  public void retryPendingNotifications() {
    retryNotificationsUseCase.execute();
  }
}

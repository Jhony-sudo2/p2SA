package com.sa.notificacion.domain;

import java.time.Duration;

/** Cuántos intentos de envío se hacen y cuánto se espera entre ellos. */
public record RetryPolicy(int maxAttempts, Duration initialInterval, Duration maxInterval) {
  public RetryPolicy {
    if (maxAttempts < 1) {
      throw new IllegalArgumentException("At least one attempt is required");
    }
  }

  public boolean allowsAnotherAttempt(int attempts) {
    return attempts < maxAttempts;
  }

  /** La espera se duplica después de cada intento, hasta el máximo configurado. */
  public Duration waitAfter(int attempts) {
    Duration wait = initialInterval;
    for (int attempt = 1; attempt < attempts; attempt++) {
      wait = wait.multipliedBy(2);
      if (wait.compareTo(maxInterval) >= 0) {
        return maxInterval;
      }
    }
    return wait;
  }
}

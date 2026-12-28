package com.sa.notificacion.shared.configs;

import feign.FeignException;
import org.springframework.boot.rabbitmq.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Qué fallos se reintentan al procesar un evento. Un error 4xx de otro servicio daría lo mismo en
 * cada intento, así que el evento va directo a la cola de fallidos.
 */
@Configuration
public class EventRetryConfiguration {
  @Bean
  RabbitListenerRetrySettingsCustomizer eventRetryCustomizer() {
    return settings -> settings.setExceptionPredicate(EventRetryConfiguration::isRetryable);
  }

  /** El listener envuelve la excepción original, por eso se revisan también las causas. */
  static boolean isRetryable(Throwable exception) {
    Throwable current = exception;
    while (current != null) {
      if (current instanceof FeignException.FeignClientException) {
        return false;
      }
      current = current.getCause();
    }
    return true;
  }
}

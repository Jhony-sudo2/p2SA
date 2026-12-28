package com.sa.empadronamiento.infrastructure.http;

import feign.FeignException;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Reintentos y límite de llamadas simultáneas (bulkhead) hacia el monolito. */
@Configuration
public class ResilienceConfiguration {
  @Bean
  Retry monolithRetry(
      @Value("${resilience.retry.max-attempts}") int maxAttempts,
      @Value("${resilience.retry.initial-interval}") Duration initialInterval) {
    RetryConfig config = RetryConfig.custom()
        .maxAttempts(maxAttempts)
        .intervalFunction(IntervalFunction.ofExponentialBackoff(initialInterval, 2))
        .retryOnException(this::isTransient)
        .build();
    return Retry.of("elecciones", config);
  }

  @Bean
  Bulkhead monolithBulkhead(
      @Value("${resilience.bulkhead.max-concurrent-calls}") int maxConcurrentCalls,
      @Value("${resilience.bulkhead.max-wait}") Duration maxWait) {
    BulkheadConfig config = BulkheadConfig.custom()
        .maxConcurrentCalls(maxConcurrentCalls)
        .maxWaitDuration(maxWait)
        .build();
    return Bulkhead.of("elecciones", config);
  }

  /** Sin respuesta (conexión rechazada o tiempo agotado) o servicio no disponible por el momento. */
  private boolean isTransient(Throwable exception) {
    if (!(exception instanceof FeignException feignException)) {
      return false;
    }
    int status = feignException.status();
    return status <= 0 || status == 502 || status == 503 || status == 504;
  }
}

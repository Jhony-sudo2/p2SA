package com.sa.votacion.infrastructure.http;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Reintentos y circuit breaker de las llamadas a empadronamiento. */
@Configuration
public class ResilienceConfiguration {
  private static final Logger LOGGER = LoggerFactory.getLogger(ResilienceConfiguration.class);

  @Bean
  Retry registrationRetry(
      @Value("${resilience.retry.max-attempts}") int maxAttempts,
      @Value("${resilience.retry.initial-interval}") Duration initialInterval) {
    RetryConfig config = RetryConfig.custom()
        .maxAttempts(maxAttempts)
        .intervalFunction(IntervalFunction.ofExponentialBackoff(initialInterval, 2))
        .retryOnException(this::isTransient)
        .build();
    return Retry.of("empadronamiento", config);
  }

  @Bean
  CircuitBreaker registrationCircuitBreaker(
      @Value("${resilience.circuit-breaker.window-size}") int windowSize,
      @Value("${resilience.circuit-breaker.minimum-calls}") int minimumCalls,
      @Value("${resilience.circuit-breaker.failure-rate}") float failureRate,
      @Value("${resilience.circuit-breaker.open-time}") Duration openTime,
      @Value("${resilience.circuit-breaker.trial-calls}") int trialCalls) {
    CircuitBreakerConfig config = CircuitBreakerConfig.custom()
        .slidingWindowSize(windowSize)
        .minimumNumberOfCalls(minimumCalls)
        .failureRateThreshold(failureRate)
        .waitDurationInOpenState(openTime)
        .permittedNumberOfCallsInHalfOpenState(trialCalls)
        .recordException(this::isServiceFailure)
        .build();
    CircuitBreaker circuitBreaker = CircuitBreaker.of("empadronamiento", config);
    circuitBreaker.getEventPublisher().onStateTransition(event -> LOGGER.warn(
        "Circuit breaker name={} transition={}",
        event.getCircuitBreakerName(), event.getStateTransition()));
    return circuitBreaker;
  }

  /** Sin respuesta (conexión rechazada o tiempo agotado) o servicio no disponible por el momento. */
  private boolean isTransient(Throwable exception) {
    if (!(exception instanceof FeignException feignException)) {
      return false;
    }
    int status = feignException.status();
    return status <= 0 || status == 502 || status == 503 || status == 504;
  }

  /** Un error 4xx no cuenta como fallo: el servicio está vivo y respondió. */
  private boolean isServiceFailure(Throwable exception) {
    if (!(exception instanceof FeignException feignException)) {
      return false;
    }
    return feignException.status() <= 0 || feignException.status() >= 500;
  }
}

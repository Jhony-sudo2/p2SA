package com.sa.notificacion.shared.configs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.boot.retry.RetryPolicySettings;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryTemplate;

class EventRetryConfigurationTest {
  private static final Request REQUEST =
      Request.create(Request.HttpMethod.GET, "/users/7/email", Map.of(), null, null, null);

  @ParameterizedTest
  @ValueSource(ints = {400, 401, 403, 404, 409})
  void aClientErrorIsNotRetried(int status) {
    assertEquals(1, attemptsWhenFailingWith(httpError(status)));
  }

  @ParameterizedTest
  @ValueSource(ints = {500, 502, 503, 504})
  void aServerErrorIsRetried(int status) {
    assertEquals(3, attemptsWhenFailingWith(httpError(status)));
  }

  @Test
  void noResponseIsRetried() {
    assertEquals(3, attemptsWhenFailingWith(new RetryableException(
        -1, "Connection refused", Request.HttpMethod.GET, (Long) null, REQUEST)));
  }

  @Test
  void anyOtherFailureIsRetried() {
    assertEquals(3, attemptsWhenFailingWith(new IllegalStateException("database down")));
  }

  /** Reintenta igual que el listener, que entrega la excepción envuelta. */
  private static int attemptsWhenFailingWith(RuntimeException failure) {
    RetryPolicySettings settings = new RetryPolicySettings();
    settings.setMaxRetries(2L);
    settings.setDelay(Duration.ofMillis(1));
    new EventRetryConfiguration().eventRetryCustomizer().customize(settings);
    AtomicInteger attempts = new AtomicInteger();
    assertThrows(RetryException.class,
        () -> new RetryTemplate(settings.createRetryPolicy()).execute(() -> {
          attempts.incrementAndGet();
          throw new ListenerExecutionFailedException("Listener failed", failure);
        }));
    return attempts.get();
  }

  private static FeignException httpError(int status) {
    return FeignException.errorStatus("findEmailById",
        Response.builder().status(status).request(REQUEST).headers(Map.of()).build());
  }
}

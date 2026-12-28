package com.sa.votacion.infrastructure.http;

import com.sa.votacion.application.exception.ServiceUnavailableException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Hace las llamadas a empadronamiento con reintentos y circuit breaker, y traduce los fallos para
 * que no salgan de la infraestructura.
 */
@Component
public class RemoteCalls {
  private final Retry retry;
  private final CircuitBreaker circuitBreaker;

  public RemoteCalls(Retry retry, CircuitBreaker circuitBreaker) {
    this.retry = retry;
    this.circuitBreaker = circuitBreaker;
  }

  /** Cada intento pasa por el circuito: si se abre, ya no se sigue reintentando. */
  public <T> T call(Supplier<T> request) {
    Supplier<T> protectedRequest = CircuitBreaker.decorateSupplier(circuitBreaker, request);
    try {
      return retry.executeSupplier(protectedRequest);
    } catch (FeignException | CallNotPermittedException exception) {
      throw new ServiceUnavailableException("A required service is not available", exception);
    }
  }

  /** Igual que {@link #call}, pero un 404 significa que el dato no existe. */
  public <T> Optional<T> find(Supplier<T> request) {
    return call(() -> {
      try {
        return Optional.ofNullable(request.get());
      } catch (FeignException.NotFound exception) {
        return Optional.empty();
      }
    });
  }
}

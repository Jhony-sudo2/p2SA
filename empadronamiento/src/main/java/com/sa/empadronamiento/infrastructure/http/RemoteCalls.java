package com.sa.empadronamiento.infrastructure.http;

import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import feign.FeignException;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.retry.Retry;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Hace las llamadas al monolito con reintentos y un límite de llamadas simultáneas, y traduce los
 * fallos para que no salgan de la infraestructura. Las operaciones que modifican datos se pueden
 * reintentar porque el monolito las identifica por el id de la SAGA.
 */
@Component
public class RemoteCalls {
  private final Retry retry;
  private final Bulkhead bulkhead;

  public RemoteCalls(Retry retry, Bulkhead bulkhead) {
    this.retry = retry;
    this.bulkhead = bulkhead;
  }

  /** El límite se aplica a cada intento: mientras se espera para reintentar no se ocupa un lugar. */
  public <T> T call(Supplier<T> request) {
    Supplier<T> protectedRequest = Bulkhead.decorateSupplier(bulkhead, request);
    try {
      return retry.executeSupplier(protectedRequest);
    } catch (FeignException | BulkheadFullException exception) {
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

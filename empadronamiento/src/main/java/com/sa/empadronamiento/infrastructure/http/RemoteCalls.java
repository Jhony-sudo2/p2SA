package com.sa.empadronamiento.infrastructure.http;

import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import feign.FeignException;
import java.util.Optional;
import java.util.function.Supplier;

/** Traduce los fallos de Feign para que no salgan de la infraestructura. */
public final class RemoteCalls {
  private RemoteCalls() {}

  public static <T> T call(Supplier<T> request) {
    try {
      return request.get();
    } catch (FeignException exception) {
      throw new ServiceUnavailableException("A required service is not available", exception);
    }
  }

  /** Igual que {@link #call}, pero un 404 significa que el dato no existe. */
  public static <T> Optional<T> find(Supplier<T> request) {
    return call(() -> {
      try {
        return Optional.ofNullable(request.get());
      } catch (FeignException.NotFound exception) {
        return Optional.empty();
      }
    });
  }
}

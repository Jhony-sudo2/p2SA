package com.sa.empadronamiento.infrastructure.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import com.sa.empadronamiento.feat.registerelectoral.application.SeatData;
import com.sa.empadronamiento.infrastructure.election.ReserveSeatResponse;
import com.sa.empadronamiento.infrastructure.election.SeatReservationClient;
import com.sa.empadronamiento.infrastructure.election.SeatReservationHttpAdapter;
import feign.FeignException;
import feign.Request;
import feign.Response;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.retry.Retry;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Usa la configuración real de reintentos y límite, con esperas cortas. */
class ResilienceTest {
  private static final UUID SAGA_ID = UUID.randomUUID();

  private final SeatReservationClient client = mock(SeatReservationClient.class);
  private final ResilienceConfiguration configuration = new ResilienceConfiguration();
  private final Retry retry = configuration.monolithRetry(3, Duration.ofMillis(1));
  private final Bulkhead bulkhead = configuration.monolithBulkhead(1, Duration.ZERO);
  private final SeatReservationHttpAdapter adapter =
      new SeatReservationHttpAdapter(client, new RemoteCalls(retry, bulkhead));

  @Test
  void retriesTheReservationWithTheSameSagaId() {
    ReserveSeatResponse seat = mock(ReserveSeatResponse.class);
    when(client.reserve(eq(SAGA_ID), any())).thenThrow(failure(503)).thenReturn(seat);

    Optional<SeatData> reserved = adapter.reserve(SAGA_ID, 1L, "0101");

    assertTrue(reserved.isPresent());
    verify(client, times(2)).reserve(eq(SAGA_ID), any());
  }

  @Test
  void doesNotRetryWhenThereAreNoSeats() {
    when(client.reserve(eq(SAGA_ID), any())).thenThrow(failure(409));

    assertTrue(adapter.reserve(SAGA_ID, 1L, "0101").isEmpty());

    verify(client, times(1)).reserve(eq(SAGA_ID), any());
  }

  @Test
  void doesNotRetryAClientError() {
    when(client.reserve(eq(SAGA_ID), any())).thenThrow(failure(400));

    assertThrows(ServiceUnavailableException.class, () -> adapter.reserve(SAGA_ID, 1L, "0101"));

    verify(client, times(1)).reserve(eq(SAGA_ID), any());
  }

  @Test
  void rejectsTheCallWithoutSendingItWhenTheLimitIsReached() {
    bulkhead.acquirePermission();

    assertThrows(ServiceUnavailableException.class, () -> adapter.release(SAGA_ID));
    verify(client, never()).release(SAGA_ID);

    bulkhead.releasePermission();
    adapter.release(SAGA_ID);
    verify(client, times(1)).release(SAGA_ID);
    assertEquals(1, bulkhead.getMetrics().getAvailableConcurrentCalls());
  }

  private FeignException failure(int status) {
    Request request = Request.create(
        Request.HttpMethod.GET, "http://service", Map.of(), null, StandardCharsets.UTF_8, null);
    Response response = Response.builder().status(status).request(request).headers(Map.of()).build();
    return FeignException.errorStatus("call", response);
  }
}

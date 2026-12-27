package com.sa.empadronamiento.infrastructure.election;

import com.sa.empadronamiento.shared.configs.ServiceFeignConfiguration;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
    name = "elecciones",
    contextId = "seatReservationClient",
    path = "/api/internal/v1/seat-reservations",
    configuration = ServiceFeignConfiguration.class)
public interface SeatReservationClient {
  @PutMapping("/{sagaId}")
  ReserveSeatResponse reserve(
      @PathVariable("sagaId") UUID sagaId, @RequestBody ReserveSeatRequest request);

  @DeleteMapping("/{sagaId}")
  void release(@PathVariable("sagaId") UUID sagaId);
}

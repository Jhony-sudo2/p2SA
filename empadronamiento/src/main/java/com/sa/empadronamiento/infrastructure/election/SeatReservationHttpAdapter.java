package com.sa.empadronamiento.infrastructure.election;

import com.sa.empadronamiento.application.port.out.ISeatReleasePort;
import com.sa.empadronamiento.feat.registerelectoral.application.SeatData;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.ISeatReservationPort;
import com.sa.empadronamiento.infrastructure.http.RemoteCalls;
import feign.FeignException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class SeatReservationHttpAdapter implements ISeatReservationPort, ISeatReleasePort {
  private final SeatReservationClient client;
  private final RemoteCalls remoteCalls;

  public SeatReservationHttpAdapter(SeatReservationClient client, RemoteCalls remoteCalls) {
    this.client = client;
    this.remoteCalls = remoteCalls;
  }

  @Override
  public Optional<SeatData> reserve(UUID sagaId, Long electionId, String municipalityCode) {
    return remoteCalls.call(() -> {
      try {
        ReserveSeatResponse seat =
            client.reserve(sagaId, new ReserveSeatRequest(electionId, municipalityCode));
        return Optional.of(new SeatData(seat.electoralTableId(), seat.tableCode(),
            seat.pollingStationId(), seat.stationCode()));
      } catch (FeignException.Conflict exception) {
        // Es una respuesta definitiva del monolito: esta SAGA no tiene ningún lugar.
        return Optional.empty();
      }
    });
  }

  @Override
  public void release(UUID sagaId) {
    remoteCalls.call(() -> {
      client.release(sagaId);
      return null;
    });
  }
}

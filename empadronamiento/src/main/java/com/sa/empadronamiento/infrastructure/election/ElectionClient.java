package com.sa.empadronamiento.infrastructure.election;

import com.sa.empadronamiento.shared.configs.ServiceFeignConfiguration;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "elecciones",contextId = "electionClient",path = "/api/internal/v1",configuration = ServiceFeignConfiguration.class)
public interface ElectionClient {
  @GetMapping("/elections/{electionId}/tables")
  List<ElectoralTableResponse> findTables(@PathVariable("electionId") Long electionId);

  @GetMapping("/elections/{electionId}/tables/available")
  List<ElectoralTableResponse> findAvailableTables(
      @PathVariable("electionId") Long electionId,
      @RequestParam("municipalityCode") String municipalityCode);

  @GetMapping("/elections/{electionId}/polling-stations")
  List<PollingStationResponse> findStations(@PathVariable("electionId") Long electionId);

  @GetMapping("/tables/{tableId}")
  ElectoralTableResponse findTable(@PathVariable("tableId") Long tableId);

  @GetMapping("/polling-stations/{stationId}")
  PollingStationResponse findStation(@PathVariable("stationId") Long stationId);
}

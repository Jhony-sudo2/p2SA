package com.sa.elecciones.elections.features.consultelectoralstructure.web;

import com.sa.elecciones.elections.features.consultelectoralstructure.application.ConsultElectoralStructureUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Interno", description = "Solo para otros servicios; exige un token de servicio")
public class ConsultElectoralStructureEndpoint {
  private final ConsultElectoralStructureUseCase useCase;

  public ConsultElectoralStructureEndpoint(ConsultElectoralStructureUseCase useCase) {
    this.useCase = useCase;
  }

  @GetMapping("/internal/v1/elections/{electionId}/tables")
  @Operation(summary = "Listar las mesas de una elección",
      security = @SecurityRequirement(name = "bearerAuth"))
  public List<ElectoralTableResponse> tables(@PathVariable Long electionId) {
    return useCase.findTables(electionId).stream().map(Mapper::toResponse).toList();
  }

  @GetMapping("/internal/v1/elections/{electionId}/tables/available")
  @Operation(summary = "Listar las mesas con cupo de un municipio",
      security = @SecurityRequirement(name = "bearerAuth"))
  public List<ElectoralTableResponse> availableTables(
      @PathVariable Long electionId, @RequestParam String municipalityCode) {
    return useCase.findAvailableTables(electionId, municipalityCode).stream()
        .map(Mapper::toResponse).toList();
  }

  @GetMapping("/internal/v1/elections/{electionId}/polling-stations")
  @Operation(summary = "Listar los centros de una elección",
      security = @SecurityRequirement(name = "bearerAuth"))
  public List<PollingStationResponse> stations(@PathVariable Long electionId) {
    return useCase.findStations(electionId).stream().map(Mapper::toResponse).toList();
  }

  @GetMapping("/internal/v1/tables/{tableId}")
  @Operation(summary = "Consultar una mesa", security = @SecurityRequirement(name = "bearerAuth"))
  public ElectoralTableResponse table(@PathVariable Long tableId) {
    return Mapper.toResponse(useCase.findTable(tableId));
  }

  @GetMapping("/internal/v1/polling-stations/{stationId}")
  @Operation(summary = "Consultar un centro", security = @SecurityRequirement(name = "bearerAuth"))
  public PollingStationResponse station(@PathVariable Long stationId) {
    return Mapper.toResponse(useCase.findStation(stationId));
  }
}

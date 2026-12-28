package com.sa.empadronamiento.feat.consultsaga.web;

import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.feat.consultsaga.application.ConsultSagaUseCase;
import com.transportes.common_security.decorators.RequireRole;
import com.transportes.common_security.exceptions.InvalidUserException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Empadronamiento", description = "Estado de las solicitudes de empadronamiento")
public class ConsultSagaEndPoint {
  private final ConsultSagaUseCase useCase;

  public ConsultSagaEndPoint(ConsultSagaUseCase useCase) {
    this.useCase = useCase;
  }

  @GetMapping("/v1/elections/{electionId}/registration-requests")
  @RequireRole("ROLE_USER")
  @Operation(summary = "Consultar mis solicitudes de empadronamiento, la más reciente primero",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Solicitudes consultadas"),
      @ApiResponse(responseCode = "401", description = "Se requiere autenticación"),
      @ApiResponse(responseCode = "403", description = "Se requiere el rol ciudadano")
  })
  public List<RegistrationRequestResponse> own(
      @PathVariable Long electionId,
      @Parameter(hidden = true) @RequestAttribute(name = "userId", required = false) Long userId) {
    if (userId == null) {
      throw new InvalidUserException("A user token is required");
    }
    return useCase.findOwn(electionId, userId).stream().map(Mapper::toRequestResponse).toList();
  }

  @GetMapping("/v1/registration-sagas")
  @RequireRole("ROLE_ADMIN")
  @Operation(summary = "Consultar las ejecuciones de la SAGA de empadronamiento",
      security = @SecurityRequirement(name = "bearerAuth"))
  public SagaPageResponse search(
      @RequestParam(required = false) Long electionId,
      @RequestParam(required = false) SagaState state,
      @Parameter(description = "Página iniciando en cero") @RequestParam(defaultValue = "0") int page,
      @Parameter(description = "Filas por página, máximo 100") @RequestParam(defaultValue = "20") int size) {
    return Mapper.toResponse(useCase.search(electionId, state, page, size));
  }

  @GetMapping("/v1/registration-sagas/{sagaId}")
  @RequireRole("ROLE_ADMIN")
  @Operation(summary = "Consultar una ejecución con sus pasos",
      security = @SecurityRequirement(name = "bearerAuth"))
  public SagaDetailResponse detail(@PathVariable UUID sagaId) {
    return Mapper.toResponse(useCase.findDetail(sagaId));
  }
}

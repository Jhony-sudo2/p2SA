package com.sa.empadronamiento.feat.consultpadron.web;

import com.sa.empadronamiento.feat.consultpadron.application.ConsultPadronUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Uso interno: common-security solo acepta tokens de servicio en /internal/v1. */
@RestController
@RequestMapping("/internal/v1/elections/{electionId}")
@Tag(name = "Interno", description = "Solo para otros servicios; exige un token de servicio")
public class ConsultPadronEndPoint {
  private final ConsultPadronUseCase useCase;

  public ConsultPadronEndPoint(ConsultPadronUseCase useCase) {
    this.useCase = useCase;
  }

  @GetMapping("/registrations/{userId}")
  @Operation(summary = "Consultar el empadronamiento de un ciudadano",
      security = @SecurityRequirement(name = "bearerAuth"))
  public PadronRegistrationResponse findRegistration(
      @PathVariable Long electionId, @PathVariable Long userId) {
    return Mapper.toResponse(useCase.findRegistration(electionId, userId));
  }

  @GetMapping("/registered-voters")
  @Operation(summary = "Contar los empadronados por municipio",
      security = @SecurityRequirement(name = "bearerAuth"))
  public List<RegisteredVotersResponse> countRegisteredVoters(@PathVariable Long electionId) {
    return useCase.countRegisteredVoters(electionId).stream().map(Mapper::toResponse).toList();
  }
}

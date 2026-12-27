package com.sa.votacion.feat.publishfinalresults.web;

import com.sa.votacion.feat.publishfinalresults.application.PublishFinalResultsUseCase;
import com.transportes.common_security.decorators.RequireRole;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/elections/{electionId}/results/final")
@Tag(name = "Resultados", description = "Publicación y consulta de resultados electorales")
public class PublishFinalResultsEndPoint {
  private final PublishFinalResultsUseCase useCase;

  public PublishFinalResultsEndPoint(PublishFinalResultsUseCase useCase) {
    this.useCase = useCase;
  }

  @PostMapping("/publication")
  @RequireRole("ROLE_ADMIN")
  @Operation(summary = "Publicar resultados definitivos",
      description = "El cuerpo incluye publicationDate para la simulación de fecha. Todos los resultados deben ser preliminares. La elección pasa a PUBLICADA.",
      security = @SecurityRequirement(name = "bearerAuth"))
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Resultados definitivos publicados"),
      @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
      @ApiResponse(responseCode = "403", description = "Se requiere rol administrador"),
      @ApiResponse(responseCode = "404", description = "Elección no encontrada"),
      @ApiResponse(responseCode = "409", description = "Resultados no disponibles para publicar")
  })
  public PublishFinalResultsResponse handle(
      @PathVariable Long electionId,
      @Valid @RequestBody PublishFinalResultsRequest request,
      @Parameter(hidden = true) @RequestAttribute("userId") Long publishedByUserId) {
    return Mapper.toResponse(useCase.execute(Mapper.toCommand(electionId, publishedByUserId, request)));
  }
}

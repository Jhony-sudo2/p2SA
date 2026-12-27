package com.sa.elecciones.elections.features.reserveseat.web;

import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/seat-reservations/{sagaId}")
@Tag(name = "Interno", description = "Solo para otros servicios; exige un token de servicio")
public class ReserveSeatEndpoint {
  private final ReserveSeatUseCase useCase;

  public ReserveSeatEndpoint(ReserveSeatUseCase useCase) {
    this.useCase = useCase;
  }

  @PutMapping
  @Operation(summary = "Reservar un lugar en una mesa del municipio",
      description = "Repetirla con la misma SAGA devuelve la misma mesa sin descontar otro lugar",
      security = @SecurityRequirement(name = "bearerAuth"))
  public ReserveSeatResponse reserve(
      @PathVariable UUID sagaId, @Valid @RequestBody ReserveSeatRequest request) {
    return Mapper.toResponse(useCase.reserve(Mapper.toCommand(sagaId, request)));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "Liberar el lugar reservado por una SAGA",
      description = "Repetirla no devuelve otro lugar; si no había reserva, impide una posterior",
      security = @SecurityRequirement(name = "bearerAuth"))
  public void release(@PathVariable UUID sagaId) {
    useCase.release(sagaId);
  }
}

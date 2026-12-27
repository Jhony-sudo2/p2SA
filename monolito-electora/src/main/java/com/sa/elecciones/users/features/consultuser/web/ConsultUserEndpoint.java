package com.sa.elecciones.users.features.consultuser.web;

import com.sa.elecciones.users.application.model.UserModel;
import com.sa.elecciones.users.features.consultuser.application.ConsultUserUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Interno", description = "Solo para otros servicios; exige un token de servicio")
public class ConsultUserEndpoint {
  private final ConsultUserUseCase useCase;

  public ConsultUserEndpoint(ConsultUserUseCase useCase) {
    this.useCase = useCase;
  }

  @GetMapping("/internal/v1/users/{userId}")
  @Operation(summary = "Consultar una cuenta", security = @SecurityRequirement(name = "bearerAuth"))
  public ConsultUserResponse handle(@PathVariable Long userId) {
    UserModel user = useCase.execute(userId);
    return new ConsultUserResponse(user.id(), user.cui(), user.active());
  }

  @GetMapping("/internal/v1/users/{userId}/email")
  @Operation(summary = "Consultar el correo de una cuenta, para enviarle notificaciones",
      security = @SecurityRequirement(name = "bearerAuth"))
  public ConsultUserEmailResponse email(@PathVariable Long userId) {
    UserModel user = useCase.execute(userId);
    return new ConsultUserEmailResponse(user.id(), user.email());
  }
}

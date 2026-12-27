package com.sa.empadronamiento.feat.simulatefault.web;

import com.sa.empadronamiento.feat.simulatefault.application.RegistrationFaultSwitch;
import com.transportes.common_security.decorators.RequireRole;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("demo")
@Tag(name = "Demostración", description = "Solo disponible en el perfil demo")
public class SimulateFaultEndPoint {
  private final RegistrationFaultSwitch faultSwitch;

  public SimulateFaultEndPoint(RegistrationFaultSwitch faultSwitch) {
    this.faultSwitch = faultSwitch;
  }

  @PostMapping("/v1/demo/registration-fault")
  @RequireRole("ROLE_ADMIN")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Operation(summary = "Hacer fallar el siguiente empadronamiento después de reservar el lugar",
      security = @SecurityRequirement(name = "bearerAuth"))
  public void arm() {
    faultSwitch.arm();
  }
}

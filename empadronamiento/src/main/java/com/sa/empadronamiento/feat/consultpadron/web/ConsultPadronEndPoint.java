package com.sa.empadronamiento.feat.consultpadron.web;

import com.sa.empadronamiento.feat.consultpadron.application.ConsultPadronUseCase;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Uso interno: common-security solo acepta tokens de servicio en /internal/v1. */
@Hidden
@RestController
@RequestMapping("/internal/v1/elections/{electionId}")
public class ConsultPadronEndPoint {
  private final ConsultPadronUseCase useCase;

  public ConsultPadronEndPoint(ConsultPadronUseCase useCase) {
    this.useCase = useCase;
  }

  @GetMapping("/registrations/{userId}")
  public PadronRegistrationResponse findRegistration(
      @PathVariable Long electionId, @PathVariable Long userId) {
    return Mapper.toResponse(useCase.findRegistration(electionId, userId));
  }

  @GetMapping("/registered-voters")
  public List<RegisteredVotersResponse> countRegisteredVoters(@PathVariable Long electionId) {
    return useCase.countRegisteredVoters(electionId).stream().map(Mapper::toResponse).toList();
  }
}

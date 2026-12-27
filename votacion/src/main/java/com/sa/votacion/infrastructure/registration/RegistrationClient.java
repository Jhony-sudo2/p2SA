package com.sa.votacion.infrastructure.registration;

import com.sa.votacion.shared.configs.ServiceFeignConfiguration;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
    name = "empadronamiento",
    contextId = "registrationClient",
    path = "/internal/v1/elections",
    configuration = ServiceFeignConfiguration.class)
public interface RegistrationClient {
  @GetMapping("/{electionId}/registrations/{userId}")
  RegistrationResponse findRegistration(
      @PathVariable("electionId") Long electionId, @PathVariable("userId") Long userId);

  @GetMapping("/{electionId}/registered-voters")
  List<RegisteredVotersResponse> countRegisteredVoters(@PathVariable("electionId") Long electionId);
}

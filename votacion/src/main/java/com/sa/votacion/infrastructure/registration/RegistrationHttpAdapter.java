package com.sa.votacion.infrastructure.registration;

import com.sa.votacion.application.model.RegisterElectoralData;
import com.sa.votacion.application.port.out.IRegistrationQueryRepository;
import com.sa.votacion.feat.consultparticipation.application.RegisteredVotersData;
import com.sa.votacion.feat.consultparticipation.application.port.out.IRegisteredVotersQuery;
import com.sa.votacion.infrastructure.http.RemoteCalls;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class RegistrationHttpAdapter
    implements IRegistrationQueryRepository, IRegisteredVotersQuery {
  private final RegistrationClient client;

  public RegistrationHttpAdapter(RegistrationClient client) {
    this.client = client;
  }

  @Override
  public Optional<RegisterElectoralData> findByElectionIdAndUserId(Long electionId, Long userId) {
    return RemoteCalls.find(() -> client.findRegistration(electionId, userId)).map(this::toData);
  }

  @Override
  public List<RegisteredVotersData> countRegisteredVoters(Long electionId) {
    return RemoteCalls.call(() -> client.countRegisteredVoters(electionId)).stream()
        .map(voters -> new RegisteredVotersData(
            voters.departmentCode(), voters.municipalityCode(), voters.registeredVoters()))
        .toList();
  }

  private RegisterElectoralData toData(RegistrationResponse registration) {
    return new RegisterElectoralData(
        registration.id(), registration.electionId(), registration.userId(),
        registration.electoralTableId(), registration.departmentCode(),
        registration.municipalityCode(), registration.enabledAtRegistration(),
        registration.registeredAt());
  }
}

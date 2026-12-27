package com.sa.empadronamiento.feat.consultpadron.application;

import com.sa.empadronamiento.application.exception.EmpadronamientoNotFoundException;
import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.application.port.out.IRegistrationQueryRepository;
import com.sa.empadronamiento.feat.consultpadron.application.port.out.IRegisteredVotersRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Datos del padrón que necesitan los demás servicios. */
@Service
public class ConsultPadronUseCase {
  private final IRegistrationQueryRepository registrationRepository;
  private final IRegisteredVotersRepository registeredVotersRepository;

  public ConsultPadronUseCase(
      IRegistrationQueryRepository registrationRepository,
      IRegisteredVotersRepository registeredVotersRepository) {
    this.registrationRepository = registrationRepository;
    this.registeredVotersRepository = registeredVotersRepository;
  }

  public RegisterElectoralData findRegistration(Long electionId, Long userId) {
    return registrationRepository.findByElectionIdAndUserId(electionId, userId)
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Electoral registration not found"));
  }

  public List<RegisteredVotersData> countRegisteredVoters(Long electionId) {
    return registeredVotersRepository.countByMunicipality(electionId);
  }
}

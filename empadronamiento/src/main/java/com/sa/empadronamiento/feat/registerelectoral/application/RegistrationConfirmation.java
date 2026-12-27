package com.sa.empadronamiento.feat.registerelectoral.application;

import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.application.saga.RegistrationSagaService;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Pasos 4 y 5: el padrón y la SAGA se confirman juntos, o ninguno. */
@Service
public class RegistrationConfirmation {
  private final RegistrationSagaService sagas;
  private final IRegisterElectoralRepository registrations;

  public RegistrationConfirmation(
      RegistrationSagaService sagas, IRegisterElectoralRepository registrations) {
    this.sagas = sagas;
    this.registrations = registrations;
  }

  @Transactional
  public RegisterElectoralData confirm(UUID sagaId, RegisterElectoralData registration) {
    // Primero la SAGA: si la recuperación ya la dio por fallida, no se guarda en el padrón.
    sagas.complete(sagaId);
    return registrations.save(registration);
  }
}

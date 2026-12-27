package com.sa.empadronamiento.feat.simulatefault.application;

import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegistrationFaultPort;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Solo en el perfil demo: hace fallar el siguiente empadronamiento justo después de la reserva. */
@Component
@Profile("demo")
public class RegistrationFaultSwitch implements IRegistrationFaultPort {
  private final AtomicBoolean armed = new AtomicBoolean();

  public void arm() {
    armed.set(true);
  }

  @Override
  public void afterReservation() {
    if (armed.getAndSet(false)) {
      throw new ServiceUnavailableException("Fallo de demostración después de la reserva.", null);
    }
  }
}

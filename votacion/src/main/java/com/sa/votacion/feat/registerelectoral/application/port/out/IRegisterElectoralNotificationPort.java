package com.sa.votacion.feat.registerelectoral.application.port.out;

import com.sa.votacion.application.model.ElectoralRegistrationCompletedData;

public interface IRegisterElectoralNotificationPort {
  void publish(ElectoralRegistrationCompletedData registration);
}

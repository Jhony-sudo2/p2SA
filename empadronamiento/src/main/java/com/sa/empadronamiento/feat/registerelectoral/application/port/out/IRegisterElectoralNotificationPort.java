package com.sa.empadronamiento.feat.registerelectoral.application.port.out;

import com.sa.empadronamiento.application.model.ElectoralRegistrationCompletedData;

public interface IRegisterElectoralNotificationPort {
  void publish(ElectoralRegistrationCompletedData registration);
}

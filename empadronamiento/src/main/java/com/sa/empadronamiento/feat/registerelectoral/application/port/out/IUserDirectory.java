package com.sa.empadronamiento.feat.registerelectoral.application.port.out;

import com.sa.empadronamiento.application.model.UserData;
import java.util.Optional;

public interface IUserDirectory {
  Optional<UserData> findUserById(Long userId);
}

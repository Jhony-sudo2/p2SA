package com.sa.elecciones.users.features.consultuser.application;

import com.sa.elecciones.users.application.api.IUserLookUp;
import com.sa.elecciones.users.application.api.UserNotFoundException;
import com.sa.elecciones.users.application.model.UserModel;
import org.springframework.stereotype.Service;

@Service
public class ConsultUserUseCase {
  private final IUserLookUp users;

  public ConsultUserUseCase(IUserLookUp users) {
    this.users = users;
  }

  public UserModel execute(Long userId) {
    return users.findById(userId).orElseThrow(() -> new UserNotFoundException(String.valueOf(userId)));
  }
}

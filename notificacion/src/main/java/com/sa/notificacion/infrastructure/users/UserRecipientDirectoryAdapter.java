package com.sa.notificacion.infrastructure.users;

import com.sa.notificacion.features.sendnotification.application.port.out.IRecipientDirectory;
import com.sa.notificacion.infrastructure.users.client.UserClient;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class UserRecipientDirectoryAdapter implements IRecipientDirectory {
  private final UserClient userLookUp;

  public UserRecipientDirectoryAdapter(UserClient userLookUp) {
    this.userLookUp = userLookUp;
  }

  @Override
  public String findEmailByUserId(Long userId) {
    return Optional.ofNullable(userLookUp.findEmailById(userId).email())
        .filter(email -> !email.isBlank())
        .orElseThrow(() -> new IllegalStateException("Notification recipient has no email: " + userId));
  }
}

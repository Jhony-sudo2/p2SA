package com.sa.empadronamiento.infrastructure.users;

import com.sa.empadronamiento.application.model.UserData;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IUserDirectory;
import com.sa.empadronamiento.infrastructure.http.RemoteCalls;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class UserHttpAdapter implements IUserDirectory {
  private final UserClient client;
  private final RemoteCalls remoteCalls;

  public UserHttpAdapter(UserClient client, RemoteCalls remoteCalls) {
    this.client = client;
    this.remoteCalls = remoteCalls;
  }

  @Override
  public Optional<UserData> findUserById(Long userId) {
    return remoteCalls.find(() -> client.findUser(userId))
        .map(user -> new UserData(user.id(), user.cui(), user.active()));
  }
}

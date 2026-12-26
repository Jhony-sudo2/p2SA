package com.sa.empadronamiento.infrastructure.users;

import com.sa.empadronamiento.shared.configs.ServiceFeignConfiguration;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
    name = "elecciones",
    contextId = "userClient",
    path = "/api/internal/v1",
    configuration = ServiceFeignConfiguration.class)
public interface UserClient {
  @GetMapping("/users/{userId}")
  UserResponse findUser(@PathVariable("userId") Long userId);
}

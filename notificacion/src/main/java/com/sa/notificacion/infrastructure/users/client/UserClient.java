package com.sa.notificacion.infrastructure.users.client;

import com.sa.notificacion.shared.configs.ServiceFeignConfiguration;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
    name = "elecciones",
    contextId = "userClient",
    path = "/api/internal/v1",
    configuration = ServiceFeignConfiguration.class)
public interface UserClient {
  @GetMapping("/users/{userId}/email")
  UserEmailResponse findEmailById(@PathVariable("userId") Long userId);
}

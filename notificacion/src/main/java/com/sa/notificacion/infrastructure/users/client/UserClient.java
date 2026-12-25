package com.sa.notificacion.infrastructure.users.client;

import java.util.Optional;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
@FeignClient
public interface UserClient {
    @GetMapping("/users/{userId}")
    Optional<String> findEmailById(Long userId);
}

package com.sa.empadronamiento;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** El servicio completo arranca contra PostgreSQL real, con sus migraciones. Sin Docker se omite. */
@SpringBootTest(properties = {
    "security.jwt.secret-key=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
    "eureka.client.enabled=false",
    "spring.rabbitmq.listener.simple.auto-startup=false",
    "spring.security.oauth2.client.registration.renap.client-id=test-client",
    "spring.security.oauth2.client.registration.renap.client-secret=test-secret"})
@Testcontainers(disabledWithoutDocker = true)
class EmpadronamientoApplicationTests {
  @Container
  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:16-alpine");

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Test
  void contextLoads() {
  }
}

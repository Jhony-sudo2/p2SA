package com.sa.elecciones.elections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** El índice uq_party_name_active de PostgreSQL impide repetir el nombre de un partido activo. */
@SpringBootTest(classes = PartyNameIT.TestApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {
        "spring.security.oauth2.client.registration.renap.client-id=test-client",
        "spring.security.oauth2.client.registration.renap.client-secret=test-secret",
        "eureka.client.enabled=false"})
@Testcontainers(disabledWithoutDocker = true)
class PartyNameIT {
  @Container
  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:16-alpine");

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Configuration(proxyBeanMethods = false)
  @EnableAutoConfiguration
  static class TestApplication {}

  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void setUp() {
    jdbc.update("TRUNCATE elections.elections CASCADE");
    jdbc.update("INSERT INTO elections.elections (id, code, name, party_registration_deadline, "
        + "candidacy_registration_deadline, voter_registration_deadline, start_date, end_date, "
        + "created_at, state) VALUES (1, 'E-1', 'Eleccion', '2027-01-01', '2027-02-01', "
        + "'2027-05-01', '2027-06-01', '2027-06-02', '2026-12-01', 'CONFIGURACION')");
  }

  @Test
  void postgresRejectsARepeatedNameIgnoringCaseAndSpaces() {
    addParty(1, "Partido Azul", "PENDIENTE");

    DuplicateKeyException exception = assertThrows(DuplicateKeyException.class,
        () -> addParty(2, "  PARTIDO azul ", "PENDIENTE"));

    assertTrue(exception.getMessage().contains("uq_party_name_active"));
    assertEquals(1, countParties());
  }

  @Test
  void theNameOfARejectedPartyCanBeUsedAgain() {
    addParty(1, "Partido Azul", "RECHAZADO");

    addParty(2, "Partido Azul", "PENDIENTE");

    assertEquals(2, countParties());
  }

  /** Código, siglas y representante cambian con el número: solo el nombre puede repetirse. */
  private void addParty(int number, String name, String state) {
    jdbc.update("INSERT INTO elections.political_party (code, election_id, created_by_user_id, "
        + "name, acronym, logo_file_id, documentation_file_id, phone, state) "
        + "VALUES (?, 1, ?, ?, ?, 'logo.png', 'documento.pdf', '12345678', ?)",
        "PAR-" + number, number, name, "P" + number, state);
  }

  private int countParties() {
    return jdbc.queryForObject("SELECT count(*) FROM elections.political_party", Integer.class);
  }
}

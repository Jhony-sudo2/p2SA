package com.sa.elecciones.elections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatCommand;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatResult;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatUseCase;
import com.sa.elecciones.elections.infrastructure.persistence.ElectionPersistenceAdapter;
import com.sa.elecciones.elections.infrastructure.persistence.SeatReservationPersistenceAdapter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Reserva y liberación contra PostgreSQL real, con las migraciones del proyecto. */
@SpringBootTest(classes = SeatReservationIT.TestApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE,
    properties = {
        "spring.security.oauth2.client.registration.renap.client-id=test-client",
        "spring.security.oauth2.client.registration.renap.client-secret=test-secret",
        "eureka.client.enabled=false"})
@Testcontainers(disabledWithoutDocker = true)
class SeatReservationIT {
  @Container
  private static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Configuration(proxyBeanMethods = false)
  @EnableAutoConfiguration
  @EntityScan("com.sa.elecciones")
  @EnableJpaRepositories("com.sa.elecciones.elections.infrastructure.persistence")
  @Import({ElectionPersistenceAdapter.class, SeatReservationPersistenceAdapter.class,
      ReserveSeatUseCase.class})
  static class TestApplication {}

  @Autowired private ReserveSeatUseCase useCase;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void setUp() {
    jdbc.update("TRUNCATE elections.elections CASCADE");
    jdbc.update("INSERT INTO elections.elections (id, code, name, party_registration_deadline, "
        + "candidacy_registration_deadline, voter_registration_deadline, start_date, end_date, "
        + "created_at, state) VALUES (1, 'E-1', 'Eleccion', '2027-01-01', '2027-02-01', "
        + "'2027-05-01', '2027-06-01', '2027-06-02', '2026-12-01', 'PROGRAMADA')");
    jdbc.update("INSERT INTO elections.polling_station (id, election_id, code, name, address, "
        + "department_code, municipality_code) VALUES (30, 1, 'CENTRO-1', 'Centro', 'Zona 1', '01', '0101')");
    addTable(40, 2);
  }

  @Test
  void repeatedReservationTakesOneSeatAndRepeatedReleaseReturnsOne() {
    UUID saga = UUID.randomUUID();

    assertEquals(40L, reserve(saga).table().id());
    assertEquals(40L, reserve(saga).table().id());
    assertEquals(1, capacity(40));

    useCase.release(saga);
    useCase.release(saga);
    assertEquals(2, capacity(40));
    assertThrows(ElectionConflictException.class, () -> reserve(saga));
    assertEquals(2, capacity(40));
  }

  @Test
  void releaseBeforeReservationAddsNoSeatAndRejectsTheLateReservation() {
    UUID saga = UUID.randomUUID();

    useCase.release(saga);

    assertThrows(ElectionConflictException.class, () -> reserve(saga));
    assertEquals(2, capacity(40));
  }

  @Test
  void concurrentSagasNeverExceedTheCapacity() throws Exception {
    addTable(41, 3);
    List<Callable<Boolean>> tasks = new ArrayList<>();
    for (int i = 0; i < 20; i++) {
      tasks.add(() -> reserved(UUID.randomUUID()));
    }

    assertEquals(5, countTrue(tasks));
    assertEquals(0, capacity(40) + capacity(41));
    assertEquals(5, jdbc.queryForObject(
        "SELECT count(*) FROM elections.seat_reservation WHERE state = 'RESERVADA'", Integer.class));
  }

  @Test
  void concurrentRetriesOfOneSagaTakeOneSeat() throws Exception {
    UUID saga = UUID.randomUUID();
    List<Callable<Boolean>> tasks = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      tasks.add(() -> reserved(saga));
    }

    assertEquals(8, countTrue(tasks));
    assertEquals(1, capacity(40));
  }

  @Test
  void releaseRacingWithItsReservationLeavesNoSeatTaken() throws Exception {
    for (int i = 0; i < 20; i++) {
      UUID saga = UUID.randomUUID();
      countTrue(List.of(() -> reserved(saga), () -> {
        useCase.release(saga);
        return true;
      }));
      assertEquals(2, capacity(40));
    }
  }

  private ReserveSeatResult reserve(UUID saga) {
    return useCase.reserve(new ReserveSeatCommand(saga, 1L, "0101"));
  }

  private boolean reserved(UUID saga) {
    try {
      reserve(saga);
      return true;
    } catch (ElectionConflictException exception) {
      return false;
    }
  }

  private int countTrue(List<Callable<Boolean>> tasks) throws Exception {
    CountDownLatch start = new CountDownLatch(1);
    try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
      List<Future<Boolean>> results = new ArrayList<>();
      for (Callable<Boolean> task : tasks) {
        results.add(executor.submit(() -> {
          start.await();
          return task.call();
        }));
      }
      start.countDown();
      int count = 0;
      for (Future<Boolean> result : results) {
        count += result.get() ? 1 : 0;
      }
      return count;
    }
  }

  private void addTable(long id, int capacity) {
    jdbc.update("INSERT INTO elections.electoral_table (id, polling_station_id, code, capacity) "
        + "VALUES (?, 30, ?, ?)", id, "MESA-" + id, capacity);
  }

  private int capacity(long id) {
    return jdbc.queryForObject(
        "SELECT capacity FROM elections.electoral_table WHERE id = ?", Integer.class, id);
  }
}

package com.sa.votacion.feat.castvote;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.model.VoterParticipationData;
import com.sa.votacion.domain.Ballot;
import com.sa.votacion.domain.BallotSelection;
import com.sa.votacion.domain.PublicOffice;
import com.sa.votacion.feat.castvote.application.CastVoteCommand;
import com.sa.votacion.feat.castvote.application.CastVoteUseCase;
import com.sa.votacion.feat.castvote.application.VoteSelectionCommand;
import com.sa.votacion.feat.castvote.application.port.out.ICastVoteRepository;
import com.sa.votacion.infrastructure.registration.RegistrationHttpAdapter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** El voto contra PostgreSQL real, con las migraciones del servicio. Solo se simula el padrón. */
@SpringBootTest(properties = {
    "security.jwt.secret-key=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
    "eureka.client.enabled=false",
    "spring.rabbitmq.listener.simple.auto-startup=false"})
@Testcontainers(disabledWithoutDocker = true)
class CastVoteIT {
  @Container
  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:16-alpine");

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @MockitoBean private RegistrationHttpAdapter registrationAdapter;
  @Autowired private CastVoteUseCase useCase;
  @Autowired private ICastVoteRepository voteRepository;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void setUp() {
    jdbc.update("TRUNCATE election, voter_participation, ballot CASCADE");
    jdbc.update("INSERT INTO election (id, code, name, start_date, end_date, state) "
        + "VALUES (?, 'ELEC-2027', 'Elecciones 2027', ?, ?, 'ABIERTA')",
        ELECTION_ID, ELECTION_START, ELECTION_END);
    when(registrationAdapter.findByElectionIdAndUserId(anyLong(), anyLong()))
        .thenReturn(Optional.of(registration()));
  }

  @Test
  void simultaneousVotesOfOneCitizenAcceptOnlyOne() throws Exception {
    int attempts = 10;
    CountDownLatch start = new CountDownLatch(1);
    List<Future<Boolean>> results = new ArrayList<>();
    try (ExecutorService executor = Executors.newFixedThreadPool(attempts)) {
      for (int attempt = 0; attempt < attempts; attempt++) {
        results.add(executor.submit(() -> {
          start.await();
          return voteIsAccepted();
        }));
      }
      start.countDown();
    }

    int acceptedVotes = 0;
    for (Future<Boolean> result : results) {
      if (result.get()) {
        acceptedVotes++;
      }
    }
    assertEquals(1, acceptedVotes);
    assertEquals(1, count("voter_participation"));
    assertEquals(1, count("ballot"));
    assertEquals(2, count("ballot_selection"));
  }

  /** Aunque el caso de uso no lo revisara, la base de datos impide la segunda participación. */
  @Test
  void postgresRejectsASecondParticipationAndSavesNoBallot() {
    saveVote(USER_ID, MUNICIPALITY_CODE);

    assertThrows(DataIntegrityViolationException.class, () -> saveVote(USER_ID, MUNICIPALITY_CODE));

    assertEquals(1, count("voter_participation"));
    assertEquals(1, count("ballot"));
  }

  /** Cada votante usa un municipio distinto para poder comparar los dos órdenes. */
  @Test
  void ballotOrderDoesNotRevealTheVotingOrder() {
    List<String> votingOrder = new ArrayList<>();
    for (long voter = 1; voter <= 20; voter++) {
      String municipalityCode = "M" + voter;
      saveVote(voter, municipalityCode);
      votingOrder.add(municipalityCode);
    }

    List<String> ballotOrder = jdbc.queryForList(
        "SELECT municipality_code FROM ballot ORDER BY id", String.class);
    List<String> selectionOrder = jdbc.queryForList(
        "SELECT ballot.municipality_code FROM ballot_selection selection "
            + "JOIN ballot ON ballot.id = selection.ballot_id "
            + "WHERE selection.public_office = 'PRESIDENCIA' ORDER BY selection.id", String.class);

    assertEquals(votingOrder.size(), ballotOrder.size());
    assertNotEquals(votingOrder, ballotOrder);
    assertNotEquals(votingOrder, selectionOrder);
    Integer ballotsWithTime = jdbc.queryForObject(
        "SELECT count(*) FROM ballot "
            + "WHERE (created_at AT TIME ZONE 'UTC')::time <> '00:00:00'", Integer.class);
    assertEquals(0, ballotsWithTime);
  }

  /** VotacionesConflictException es la que la API responde como 409; cualquier otra hace fallar la prueba. */
  private boolean voteIsAccepted() {
    CastVoteCommand command = new CastVoteCommand(ELECTION_ID, USER_ID, VOTE_DATE, List.of(
        new VoteSelectionCommand("PRESIDENCIA", null, true),
        new VoteSelectionCommand("ALCALDIA", null, true)));
    try {
      return useCase.execute(command).accepted();
    } catch (VotacionesConflictException exception) {
      return false;
    }
  }

  private void saveVote(Long userId, String municipalityCode) {
    Ballot ballot = Ballot.cast(ELECTION_ID, municipalityCode, List.of(
        new BallotSelection(PublicOffice.PRESIDENCIA, null, true),
        new BallotSelection(PublicOffice.ALCALDIA, null, true)), List.of());
    voteRepository.saveParticipationAndAnonymousBallot(
        new VoterParticipationData(ELECTION_ID, userId, TABLE_ID, VOTE_DATE), ballot);
  }

  private int count(String table) {
    return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
  }
}

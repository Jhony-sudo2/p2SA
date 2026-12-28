package com.sa.votacion;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sa.votacion.infrastructure.events.FinalResultsPublisher;
import com.sa.votacion.infrastructure.registration.RegistrationHttpAdapter;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Las reglas de la elección vistas desde la API: horario de votación y publicación de resultados. */
@SpringBootTest(properties = {
    "security.jwt.secret-key=" + ElectionRulesApiIT.SECRET_KEY,
    "eureka.client.enabled=false",
    "spring.rabbitmq.listener.simple.auto-startup=false"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ElectionRulesApiIT {
  static final String SECRET_KEY = "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=";

  @Container
  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:16-alpine");

  @DynamicPropertySource
  static void databaseProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @Autowired private MockMvc mockMvc;
  @MockitoBean private RegistrationHttpAdapter registrationAdapter;
  @MockitoBean private FinalResultsPublisher finalResultsPublisher;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void setUp() {
    jdbc.update("TRUNCATE election, voter_participation, ballot, election_result CASCADE");
  }

  @Test
  void votingAfterTheScheduleReturns409() throws Exception {
    addElection("ABIERTA");
    when(registrationAdapter.findByElectionIdAndUserId(anyLong(), anyLong()))
        .thenReturn(Optional.of(registration()));

    postAs("ROLE_USER", "/votes", "{\"evaluationDate\":\"" + ELECTION_END + "\",\"selections\":["
        + "{\"publicOffice\":\"PRESIDENCIA\",\"blank\":true},"
        + "{\"publicOffice\":\"ALCALDIA\",\"blank\":true}]}")
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value("Evaluation date is outside the voting period"));
  }

  @Test
  void resultsGoFromUnpublishedToPreliminaryToFinalOnlyOnce() throws Exception {
    addElection("CERRADA");
    addUnpublishedResult("PRESIDENCIA", "NACIONAL", "NACIONAL");
    addUnpublishedResult("ALCALDIA", "MUNICIPAL", MUNICIPALITY_CODE);

    publish("final", ELECTION_END).andExpect(status().isConflict());
    publish("preliminary", ELECTION_END.minusSeconds(1)).andExpect(status().isConflict());
    assertEquals(2, countResults("SIN_PUBLICAR"));

    publish("preliminary", ELECTION_END).andExpect(status().isOk());
    assertEquals(2, countResults("PRELIMINAR"));
    publish("preliminary", ELECTION_END).andExpect(status().isConflict());

    publish("final", ELECTION_END).andExpect(status().isOk());
    assertEquals(2, countResults("DEFINITIVO"));
    assertEquals("PUBLICADA", jdbc.queryForObject("SELECT state FROM election", String.class));
    publish("final", ELECTION_END).andExpect(status().isConflict());
  }

  private ResultActions publish(String results, OffsetDateTime publicationDate) throws Exception {
    return postAs("ROLE_ADMIN", "/results/" + results + "/publication",
        "{\"publicationDate\":\"" + publicationDate + "\"}");
  }

  private ResultActions postAs(String role, String path, String body) throws Exception {
    return mockMvc.perform(post("/v1/elections/" + ELECTION_ID + path)
        .header(HttpHeaders.AUTHORIZATION, userToken(role))
        .contentType(MediaType.APPLICATION_JSON)
        .content(body));
  }

  private void addElection(String state) {
    jdbc.update("INSERT INTO election (id, code, name, start_date, end_date, state) "
        + "VALUES (?, 'ELEC-2027', 'Elecciones 2027', ?, ?, ?)",
        ELECTION_ID, ELECTION_START, ELECTION_END, state);
  }

  private void addUnpublishedResult(String publicOffice, String scope, String scopeCode) {
    jdbc.update("INSERT INTO election_result (election_id, public_office, scope, scope_code, calculated_at) "
        + "VALUES (?, ?, ?, ?, ?)", ELECTION_ID, publicOffice, scope, scopeCode, ELECTION_END);
  }

  private int countResults(String publicationState) {
    return jdbc.queryForObject("SELECT count(*) FROM election_result WHERE publication_state = ?",
        Integer.class, publicationState);
  }

  private String userToken(String role) {
    Instant expiration = Instant.now().plusSeconds(300);
    String token = Jwts.builder()
        .claim("userId", 4242L)
        .claim("roles", List.of(role))
        .setSubject("api-test@example.com")
        .setIssuedAt(Date.from(expiration.minusSeconds(600)))
        .setExpiration(Date.from(expiration))
        .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET_KEY)), SignatureAlgorithm.HS256)
        .compact();
    return "Bearer " + token;
  }
}

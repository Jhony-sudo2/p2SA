package com.sa.votacion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sa.votacion.shared.security.ServiceTokenIssuer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Pruebas de API (MockMvc): 401 sin un token válido, 403 sin permiso, y ambos como Problem Details. */
@SpringBootTest(properties = {
    "security.jwt.secret-key=" + ApiSecurityIT.SECRET_KEY,
    "eureka.client.enabled=false",
    "spring.rabbitmq.listener.simple.auto-startup=false"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ApiSecurityIT {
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
  @Autowired private ServiceTokenIssuer serviceTokenIssuer;

  @Test
  void votingWithoutATokenReturns401() throws Exception {
    mockMvc.perform(post("/v1/elections/1/votes")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"evaluationDate\":\"2027-06-01T12:00:00-06:00\",\"selections\":[{\"publicOffice\":\"PRESIDENCIA\",\"blank\":true},{\"publicOffice\":\"ALCALDIA\",\"blank\":true}]}"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/v1/elections/1/votes"));
  }

  @Test
  void anInvalidTokenReturns401() throws Exception {
    mockMvc.perform(post("/v1/elections/1/votes")
            .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-valid-jwt")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"evaluationDate\":\"2027-06-01T12:00:00-06:00\",\"selections\":[{\"publicOffice\":\"PRESIDENCIA\",\"blank\":true},{\"publicOffice\":\"ALCALDIA\",\"blank\":true}]}"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/v1/elections/1/votes"));
  }

  @Test
  void anExpiredTokenReturns401() throws Exception {
    mockMvc.perform(post("/v1/elections/999/results/final/publication")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_ADMIN", Instant.now().minusSeconds(60)))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"publicationDate\":\"2027-06-02T12:00:00-06:00\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/v1/elections/999/results/final/publication"));
  }

  @Test
  void aCitizenCannotPublishResults() throws Exception {
    mockMvc.perform(post("/v1/elections/999/results/final/publication")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_USER"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"publicationDate\":\"2027-06-02T12:00:00-06:00\"}"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.instance").value("/v1/elections/999/results/final/publication"));
  }

  @Test
  void aServiceCannotVote() throws Exception {
    mockMvc.perform(post("/v1/elections/1/votes")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceTokenIssuer.issue())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"evaluationDate\":\"2027-06-01T12:00:00-06:00\",\"selections\":[{\"publicOffice\":\"PRESIDENCIA\",\"blank\":true},{\"publicOffice\":\"ALCALDIA\",\"blank\":true}]}"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.instance").value("/v1/elections/1/votes"));
  }

  /** Con el rol correcto llega al caso de uso, que no encuentra la elección. */
  @Test
  void anAdministratorPassesTheRoleCheck() throws Exception {
    mockMvc.perform(post("/v1/elections/999/results/final/publication")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_ADMIN"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"publicationDate\":\"2027-06-02T12:00:00-06:00\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void participationIsPublic() throws Exception {
    mockMvc.perform(get("/v1/elections/999/participation"))
        .andExpect(status().isNotFound());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ROLE_ADMIN", "ROLE_REVIEWER"})
  void onlyCitizensCanVote(String role) throws Exception {
    mockMvc.perform(post("/v1/elections/1/votes")
            .header(HttpHeaders.AUTHORIZATION, userToken(role))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"evaluationDate\":\"2027-06-01T12:00:00-06:00\",\"selections\":[{\"publicOffice\":\"PRESIDENCIA\",\"blank\":true},{\"publicOffice\":\"ALCALDIA\",\"blank\":true}]}"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403));
  }

  @ParameterizedTest
  @ValueSource(strings = {"ROLE_ADMIN", "ROLE_REVIEWER"})
  void onlyCitizensCanConsultTheirBallot(String role) throws Exception {
    mockMvc.perform(get("/v1/elections/999/ballot")
            .header(HttpHeaders.AUTHORIZATION, userToken(role)))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403));
  }

  /** Con el rol correcto llega al caso de uso, que no encuentra la elección. */
  @Test
  void aCitizenPassesTheRoleCheckForTheBallot() throws Exception {
    mockMvc.perform(get("/v1/elections/999/ballot")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_USER")))
        .andExpect(status().isNotFound());
  }

  private String userToken(String role) {
    return userToken(role, Instant.now().plusSeconds(300));
  }

  /** Un token con los mismos datos que el que emite el monolito al iniciar sesión. */
  private String userToken(String role, Instant expiration) {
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

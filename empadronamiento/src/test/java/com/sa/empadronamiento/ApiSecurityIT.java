package com.sa.empadronamiento;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sa.empadronamiento.shared.security.ServiceTokenIssuer;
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
    "spring.rabbitmq.listener.simple.auto-startup=false",
    "spring.security.oauth2.client.registration.renap.client-id=test-client",
    "spring.security.oauth2.client.registration.renap.client-secret=test-secret"})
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
  void registeringWithoutATokenReturns401() throws Exception {
    mockMvc.perform(post("/v1/elections/1/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"registrationDate\":\"2027-05-01\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/v1/elections/1/register"));
  }

  @Test
  void anInvalidTokenReturns401() throws Exception {
    mockMvc.perform(post("/v1/elections/1/register")
            .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-valid-jwt")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"registrationDate\":\"2027-05-01\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/v1/elections/1/register"));
  }

  @Test
  void anExpiredTokenReturns401() throws Exception {
    mockMvc.perform(get("/v1/elections/999/electoral-roll")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_ADMIN", Instant.now().minusSeconds(60))))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/v1/elections/999/electoral-roll"));
  }

  @Test
  void aCitizenCannotReadTheElectoralRoll() throws Exception {
    mockMvc.perform(get("/v1/elections/999/electoral-roll")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_USER")))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.instance").value("/v1/elections/999/electoral-roll"));
  }

  @Test
  void aServiceCannotRegisterAsAVoter() throws Exception {
    mockMvc.perform(post("/v1/elections/1/register")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceTokenIssuer.issue())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"registrationDate\":\"2027-05-01\"}"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.instance").value("/v1/elections/1/register"));
  }

  /** Con el rol correcto llega al caso de uso, que no encuentra la elección. */
  @Test
  void anAdministratorPassesTheRoleCheck() throws Exception {
    mockMvc.perform(get("/v1/elections/999/electoral-roll")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_ADMIN")))
        .andExpect(status().isNotFound());
  }

  @Test
  void internalEndpointWithoutATokenReturns401() throws Exception {
    mockMvc.perform(get("/internal/v1/elections/1/registered-voters"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/internal/v1/elections/1/registered-voters"));
  }

  @Test
  void internalEndpointRejectsUserTokens() throws Exception {
    mockMvc.perform(get("/internal/v1/elections/1/registered-voters")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_ADMIN")))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403))
        .andExpect(jsonPath("$.instance").value("/internal/v1/elections/1/registered-voters"));
  }

  @Test
  void internalEndpointAcceptsServiceTokens() throws Exception {
    mockMvc.perform(get("/internal/v1/elections/1/registered-voters")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceTokenIssuer.issue()))
        .andExpect(status().isOk());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ROLE_ADMIN", "ROLE_REVIEWER"})
  void onlyCitizensCanRegisterAsVoters(String role) throws Exception {
    mockMvc.perform(post("/v1/elections/1/register")
            .header(HttpHeaders.AUTHORIZATION, userToken(role))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"registrationDate\":\"2027-05-01\"}"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403));
  }

  @ParameterizedTest
  @ValueSource(strings = {"ROLE_ADMIN", "ROLE_REVIEWER"})
  void onlyCitizensCanConsultTheirRegistration(String role) throws Exception {
    mockMvc.perform(get("/v1/elections/999/registration")
            .header(HttpHeaders.AUTHORIZATION, userToken(role)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403));
    mockMvc.perform(get("/v1/elections/999/registration-requests")
            .header(HttpHeaders.AUTHORIZATION, userToken(role)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403));
  }

  @Test
  void aCitizenPassesTheRoleCheck() throws Exception {
    mockMvc.perform(get("/v1/elections/999/registration")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_USER")))
        .andExpect(status().isNotFound());
    mockMvc.perform(get("/v1/elections/999/registration-requests")
            .header(HttpHeaders.AUTHORIZATION, userToken("ROLE_USER")))
        .andExpect(status().isOk());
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

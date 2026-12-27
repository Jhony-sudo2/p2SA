package com.sa.elecciones;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sa.elecciones.elections.application.api.IElection;
import com.sa.elecciones.elections.application.model.ElectoralTableData;
import com.sa.elecciones.elections.features.consultelectoralstructure.application.ConsultElectoralStructureUseCase;
import com.sa.elecciones.elections.features.consultelectoralstructure.web.ConsultElectoralStructureEndpoint;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatCommand;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatResult;
import com.sa.elecciones.elections.features.reserveseat.application.ReserveSeatUseCase;
import com.sa.elecciones.elections.features.reserveseat.web.ReserveSeatEndpoint;
import com.sa.elecciones.elections.infrastructure.errors.ElectionExceptionHandler;
import com.sa.elecciones.shared.configs.HeaderAuthInterceptor;
import com.sa.elecciones.shared.configs.InternalAccessInterceptor;
import com.sa.elecciones.shared.configs.WebConfig;
import com.sa.elecciones.shared.errors.GlobalExceptionHandler;
import com.sa.elecciones.users.application.api.IUserLookUp;
import com.sa.elecciones.users.application.model.AuthenticatedUser;
import com.sa.elecciones.users.application.model.UserModel;
import com.sa.elecciones.users.features.consultuser.application.ConsultUserUseCase;
import com.sa.elecciones.users.features.consultuser.web.ConsultUserEndpoint;
import com.sa.elecciones.users.infrastructure.security.JwtTokenAdapter;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotatedBeanDefinitionReader;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.GenericWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** Usa el WebConfig real para comprobar que las rutas internas quedan protegidas. */
class InternalEndpointsTest {
  private static final String TABLES = "/api/internal/v1/elections/1/tables/available";

  private final IElection elections = mock(IElection.class);
  private final IUserLookUp users = mock(IUserLookUp.class);
  private final ReserveSeatUseCase seats = mock(ReserveSeatUseCase.class);
  private final JwtTokenAdapter tokens =
      new JwtTokenAdapter("dGVzdC1rZXktbXVzdC1iZS1tb3JlLXRoYW4tMzItYnl0ZXM=", 60_000);
  private GenericWebApplicationContext context;
  private MockMvc mockMvc;

  @EnableWebMvc
  static class MvcConfiguration {}

  @BeforeEach
  void setUp() {
    context = new GenericWebApplicationContext();
    context.setServletContext(new MockServletContext());
    new AnnotatedBeanDefinitionReader(context).register(MvcConfiguration.class, WebConfig.class, InternalAccessInterceptor.class,
        GlobalExceptionHandler.class, ElectionExceptionHandler.class,
        ConsultElectoralStructureUseCase.class, ConsultElectoralStructureEndpoint.class,
        ConsultUserUseCase.class, ConsultUserEndpoint.class,
        ReserveSeatEndpoint.class);
    context.registerBean(IElection.class, () -> elections);
    context.registerBean(IUserLookUp.class, () -> users);
    context.registerBean(ReserveSeatUseCase.class, () -> seats);
    context.registerBean(HeaderAuthInterceptor.class, () -> new HeaderAuthInterceptor(tokens));
    context.refresh();
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @AfterEach
  void tearDown() {
    context.close();
  }

  @Test
  void rejectsRequestsWithoutToken() throws Exception {
    mockMvc.perform(get(TABLES).contextPath("/api").param("municipalityCode", "0101"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void rejectsUserTokensEvenFromAdministrators() throws Exception {
    String token = tokens.issue(new AuthenticatedUser(
        1L, "1234567890123", "admin@example.com", "Ana", "Admin", List.of("ROLE_ADMIN"))).value();

    mockMvc.perform(get(TABLES).contextPath("/api").param("municipalityCode", "0101")
            .header("Authorization", "Bearer " + token))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status").value(403));
  }

  @Test
  void servesTablesToServices() throws Exception {
    when(elections.findTablesByElectionIdAndMunicipalityCode(1L, "0101")).thenReturn(List.of(
        new ElectoralTableData(40L, 30L, "CENTRO-01", "MESA-1", 5, null, null)));

    mockMvc.perform(get(TABLES).contextPath("/api").param("municipalityCode", "0101")
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(40))
        .andExpect(jsonPath("$[0].pollingStationId").value(30))
        .andExpect(jsonPath("$[0].stationCode").value("CENTRO-01"))
        .andExpect(jsonPath("$[0].capacity").value(5));
  }

  @Test
  void servesUsersToServicesAndReturns404WhenMissing() throws Exception {
    when(users.findById(7L)).thenReturn(Optional.of(new UserModel(
        7L, "1234567890123", true, "user@example.com", LocalDate.of(2000, 1, 1))));

    mockMvc.perform(get("/api/internal/v1/users/7").contextPath("/api")
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cui").value("1234567890123"))
        .andExpect(jsonPath("$.active").value(true))
        .andExpect(jsonPath("$.email").doesNotExist());
    mockMvc.perform(get("/api/internal/v1/users/7/email").contextPath("/api")
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("user@example.com"))
        .andExpect(jsonPath("$.cui").doesNotExist());
    mockMvc.perform(get("/api/internal/v1/users/8").contextPath("/api")
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isNotFound());
  }

  @Test
  void reservesAndReleasesSeatsOnlyForServices() throws Exception {
    UUID saga = UUID.randomUUID();
    String path = "/api/internal/v1/seat-reservations/" + saga;
    String body = "{\"electionId\":1,\"municipalityCode\":\"0101\"}";
    when(seats.reserve(new ReserveSeatCommand(saga, 1L, "0101"))).thenReturn(new ReserveSeatResult(
        saga, new ElectoralTableData(40L, 30L, "CENTRO-01", "MESA-1", 5, null, null)));

    mockMvc.perform(put(path).contextPath("/api").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isUnauthorized());
    mockMvc.perform(put(path).contextPath("/api").contentType(MediaType.APPLICATION_JSON).content(body)
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sagaId").value(saga.toString()))
        .andExpect(jsonPath("$.electoralTableId").value(40))
        .andExpect(jsonPath("$.pollingStationId").value(30))
        .andExpect(jsonPath("$.stationCode").value("CENTRO-01"))
        .andExpect(jsonPath("$.tableCode").value("MESA-1"));
    mockMvc.perform(put(path).contextPath("/api").contentType(MediaType.APPLICATION_JSON).content("{}")
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isBadRequest());
    mockMvc.perform(delete(path).contextPath("/api")
            .header("Authorization", "Bearer " + serviceToken()))
        .andExpect(status().isNoContent());
    verify(seats).release(saga);
  }

  private String serviceToken() {
    return tokens.issueServiceToken("empadronamiento").value();
  }
}

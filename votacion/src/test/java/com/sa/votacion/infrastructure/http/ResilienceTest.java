package com.sa.votacion.infrastructure.http;

import static com.sa.votacion.VotacionesTestFixtures.ELECTION_ID;
import static com.sa.votacion.VotacionesTestFixtures.USER_ID;
import static com.sa.votacion.VotacionesTestFixtures.election;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sa.votacion.application.exception.ServiceUnavailableException;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.feat.consultparticipation.application.ConsultParticipationUseCase;
import com.sa.votacion.feat.consultparticipation.application.port.out.IConsultParticipationRepository;
import com.sa.votacion.feat.consultparticipation.web.ConsultParticipationEndPoint;
import com.sa.votacion.infrastructure.errors.VotacionesExceptionHandler;
import com.sa.votacion.infrastructure.registration.RegistrationClient;
import com.sa.votacion.infrastructure.registration.RegistrationHttpAdapter;
import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Usa la configuración real de reintentos y circuito, con esperas cortas. */
class ResilienceTest {
  private static final Duration OPEN_TIME = Duration.ofMillis(200);

  private final RegistrationClient client = mock(RegistrationClient.class);
  private final ResilienceConfiguration configuration = new ResilienceConfiguration();
  private final Retry retry = configuration.registrationRetry(3, Duration.ofMillis(1));
  private final CircuitBreaker circuitBreaker =
      configuration.registrationCircuitBreaker(10, 5, 50, OPEN_TIME, 2);
  private final RegistrationHttpAdapter adapter =
      new RegistrationHttpAdapter(client, new RemoteCalls(retry, circuitBreaker));

  @Test
  void retriesATransientErrorUntilTheServiceAnswers() {
    when(client.countRegisteredVoters(ELECTION_ID))
        .thenThrow(timeout())
        .thenThrow(failure(503))
        .thenReturn(List.of());

    assertTrue(adapter.countRegisteredVoters(ELECTION_ID).isEmpty());

    verify(client, times(3)).countRegisteredVoters(ELECTION_ID);
  }

  @Test
  void doesNotRetryClientErrorsNorOpensTheCircuitWithThem() {
    when(client.countRegisteredVoters(ELECTION_ID)).thenThrow(failure(403));

    for (int request = 0; request < 10; request++) {
      assertThrows(ServiceUnavailableException.class,
          () -> adapter.countRegisteredVoters(ELECTION_ID));
    }

    verify(client, times(10)).countRegisteredVoters(ELECTION_ID);
    assertEquals(CircuitBreaker.State.CLOSED, circuitBreaker.getState());
  }

  @Test
  void anUnregisteredCitizenIsAnAnswerAndNotAFailure() {
    when(client.findRegistration(ELECTION_ID, USER_ID)).thenThrow(failure(404));

    assertTrue(adapter.findByElectionIdAndUserId(ELECTION_ID, USER_ID).isEmpty());

    verify(client, times(1)).findRegistration(ELECTION_ID, USER_ID);
  }

  @Test
  void answersProblemDetailsOnTimeoutAndStopsCallingWhenTheCircuitOpens() throws Exception {
    when(client.countRegisteredVoters(ELECTION_ID)).thenThrow(timeout());
    MockMvc mockMvc = participationEndPoint();

    // Tres intentos en la primera petición y dos en la segunda: el quinto fallo abre el circuito.
    for (int request = 0; request < 4; request++) {
      mockMvc.perform(get("/v1/elections/{electionId}/participation", ELECTION_ID))
          .andExpect(status().isServiceUnavailable())
          .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
          .andExpect(jsonPath("$.status").value(503))
          .andExpect(jsonPath("$.detail").value("A required service is not available"));
    }

    assertEquals(CircuitBreaker.State.OPEN, circuitBreaker.getState());
    verify(client, times(5)).countRegisteredVoters(ELECTION_ID);
  }

  @Test
  void closesTheCircuitWhenTheServiceRecovers() throws Exception {
    circuitBreaker.transitionToOpenState();
    when(client.countRegisteredVoters(ELECTION_ID)).thenReturn(List.of());
    Thread.sleep(OPEN_TIME.toMillis() + 100);

    adapter.countRegisteredVoters(ELECTION_ID);
    adapter.countRegisteredVoters(ELECTION_ID);

    assertEquals(CircuitBreaker.State.CLOSED, circuitBreaker.getState());
  }

  private MockMvc participationEndPoint() {
    IElectionQueryRepository electionRepository = mock(IElectionQueryRepository.class);
    when(electionRepository.findElectionById(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.ABIERTA)));
    ConsultParticipationUseCase useCase = new ConsultParticipationUseCase(
        electionRepository, adapter, mock(IConsultParticipationRepository.class));
    return MockMvcBuilders.standaloneSetup(new ConsultParticipationEndPoint(useCase))
        .setControllerAdvice(new VotacionesExceptionHandler())
        .build();
  }

  private RetryableException timeout() {
    Request request = Request.create(
        Request.HttpMethod.GET, "http://service", Map.of(), null, StandardCharsets.UTF_8, null);
    return new RetryableException(-1, "Read timed out", Request.HttpMethod.GET,
        new SocketTimeoutException("Read timed out"), (Long) null, request);
  }

  private FeignException failure(int status) {
    Request request = Request.create(
        Request.HttpMethod.GET, "http://service", Map.of(), null, StandardCharsets.UTF_8, null);
    Response response = Response.builder().status(status).request(request).headers(Map.of()).build();
    return FeignException.errorStatus("call", response);
  }
}

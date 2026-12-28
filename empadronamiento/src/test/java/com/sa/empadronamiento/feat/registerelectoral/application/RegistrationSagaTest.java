package com.sa.empadronamiento.feat.registerelectoral.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.application.model.UserData;
import com.sa.empadronamiento.application.port.out.IElectionQueryRepository;
import com.sa.empadronamiento.application.port.out.IRegistrationSagaRepository;
import com.sa.empadronamiento.application.port.out.ISeatReleasePort;
import com.sa.empadronamiento.application.saga.RegistrationSagaService;
import com.sa.empadronamiento.application.saga.SeatCompensator;
import com.sa.empadronamiento.domain.ElectionState;
import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.domain.SagaNotActiveException;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.domain.SagaStepResult;
import com.sa.empadronamiento.feat.recoversagas.application.RecoverSagasUseCase;
import com.sa.empadronamiento.feat.registerelectoral.application.error.AlreadyRegisteredForElectionException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.ElectionInvalidStateForRegistrationException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.TablesNotFoundException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.UserInvalidAgeException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.UserInvalidException;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralNotificationPort;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralRepository;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.ISeatReservationPort;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IUserDirectory;
import com.sa.empadronamiento.integrations.renap.api.Citizen;
import com.sa.empadronamiento.integrations.renap.api.IRenap;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Recorre la SAGA completa; solo se simulan los otros servicios y las tablas. */
class RegistrationSagaTest {
  private static final RegisterElectoralCommand COMMAND =
      new RegisterElectoralCommand(1L, 7L, LocalDate.of(2027, 5, 10));

  private final IUserDirectory users = mock(IUserDirectory.class);
  private final IRenap renap = mock(IRenap.class);
  private final IElectionQueryRepository elections = mock(IElectionQueryRepository.class);
  private final ISeatReservationPort reservations = mock(ISeatReservationPort.class);
  private final ISeatReleasePort releases = mock(ISeatReleasePort.class);
  private final IRegisterElectoralRepository roll = mock(IRegisterElectoralRepository.class);
  private final IRegisterElectoralNotificationPort notifications =
      mock(IRegisterElectoralNotificationPort.class);

  private final InMemorySagas repository = new InMemorySagas();
  private final RegistrationSagaService sagas = new RegistrationSagaService(repository);
  private final SeatCompensator compensator = new SeatCompensator(releases, sagas);
  private final RecoverSagasUseCase recovery =
      new RecoverSagasUseCase(repository, sagas, compensator, Duration.ZERO);
  private final RegisterElectoralUseCase useCase = new RegisterElectoralUseCase(
      users, renap, elections, reservations, roll, new RegistrationConfirmation(sagas, roll),
      sagas, compensator, notifications, Optional.empty());

  @BeforeEach
  void givenAnEligibleCitizenAndAFreeSeat() {
    when(elections.findElectionById(1L)).thenReturn(Optional.of(new ElectionData(
        1L, "ELEC-2027", "Elecciones 2027", OffsetDateTime.parse("2027-05-15T23:59:00-06:00"),
        OffsetDateTime.parse("2027-06-01T06:00:00-06:00"), ElectionState.PROGRAMADA)));
    when(users.findUserById(7L)).thenReturn(Optional.of(new UserData(7L, "123", true)));
    givenBirthDate(LocalDate.of(1990, 1, 1));
    when(reservations.reserve(any(), any(), any()))
        .thenReturn(Optional.of(new SeatData(40L, "MESA-1", 30L, "CENTRO-1")));
    when(roll.save(any())).thenAnswer(call -> {
      RegisterElectoralData data = call.getArgument(0);
      return new RegisterElectoralData(91L, data.electionId(), data.userId(), data.electoralTableId(),
          data.departmentCode(), data.municipalityCode(), true, data.registeredAt());
    });
  }

  @Test
  void completesAndKeepsTheSeat() {
    RegisterElectoralResult result = useCase.execute(COMMAND);

    assertEquals(91L, result.id());
    assertEquals(40L, result.assignedTableId());
    assertEquals(30L, result.assignedPollingStationId());
    assertEquals(SagaState.COMPLETADA, repository.saga.getState());
    assertEquals(40L, repository.saga.getElectoralTableId());
    verifyNoInteractions(releases);
    verify(notifications).publish(any());
  }

  @Test
  void compensatesWhenItFailsAfterTheReservation() {
    RegisterElectoralUseCase failing = new RegisterElectoralUseCase(
        users, renap, elections, reservations, roll, new RegistrationConfirmation(sagas, roll),
        sagas, compensator, notifications, Optional.of(() -> {
          throw new ServiceUnavailableException("Fallo provocado", null);
        }));

    assertThrows(ServiceUnavailableException.class, () -> failing.execute(COMMAND));

    verify(releases).release(repository.saga.getId());
    verify(roll, never()).save(any());
    verify(notifications, never()).publish(any());
    assertEquals(SagaState.COMPENSADA, repository.saga.getState());
    assertEquals("Fallo provocado", repository.saga.getFailureReason());
    assertEquals(List.of(
        "VALIDAR_ELECCION COMPLETADO", "VALIDAR_CIUDADANO COMPLETADO", "RESERVAR_LUGAR INICIADO",
        "RESERVAR_LUGAR COMPLETADO", "RESERVAR_LUGAR FALLIDO", "LIBERAR_LUGAR INICIADO",
        "LIBERAR_LUGAR COMPLETADO"), repository.steps);
  }

  @Test
  void releasesTheSeatEvenIfTheReservationNeverAnswered() {
    when(reservations.reserve(any(), any(), any()))
        .thenThrow(new ServiceUnavailableException("A required service is not available", null));

    assertThrows(ServiceUnavailableException.class, () -> useCase.execute(COMMAND));

    verify(releases).release(repository.saga.getId());
    assertEquals(SagaState.COMPENSADA, repository.saga.getState());
  }

  @Test
  void hasNothingToReleaseWhenThereAreNoSeats() {
    when(reservations.reserve(any(), any(), any())).thenReturn(Optional.empty());

    assertThrows(TablesNotFoundException.class, () -> useCase.execute(COMMAND));

    verifyNoInteractions(releases);
    assertEquals(SagaState.FALLIDA, repository.saga.getState());
  }

  @Test
  void recoveryRetriesAReleaseThatFailed() {
    when(reservations.reserve(any(), any(), any()))
        .thenThrow(new ServiceUnavailableException("A required service is not available", null));
    doThrow(new ServiceUnavailableException("down", null)).doNothing().when(releases).release(any());

    assertThrows(ServiceUnavailableException.class, () -> useCase.execute(COMMAND));
    assertEquals(SagaState.COMPENSANDO, repository.saga.getState());

    recovery.execute();
    recovery.execute();

    assertEquals(SagaState.COMPENSADA, repository.saga.getState());
    assertEquals(2, repository.saga.getReleaseAttempts());
    verify(releases, times(2)).release(repository.saga.getId());
  }

  @Test
  void aRecoveredSagaCanNoLongerReachTheRoll() {
    when(reservations.reserve(any(), any(), any())).thenAnswer(call -> {
      recovery.execute(); // La reserva tardó tanto que la recuperación dio la SAGA por fallida.
      return Optional.of(new SeatData(40L, "MESA-1", 30L, "CENTRO-1"));
    });

    assertThrows(SagaNotActiveException.class, () -> useCase.execute(COMMAND));

    verify(roll, never()).save(any());
    verify(releases).release(repository.saga.getId());
    assertEquals(SagaState.COMPENSADA, repository.saga.getState());
  }

  @Test
  void rejectsBeforeReservingWithoutAnythingToUndo() {
    givenBirthDate(LocalDate.of(2010, 1, 1));
    assertThrows(UserInvalidAgeException.class, () -> useCase.execute(COMMAND));
    assertEquals(SagaState.FALLIDA, repository.saga.getState());

    when(roll.existsByElectionIdAndUserId(1L, 7L)).thenReturn(true);
    assertThrows(AlreadyRegisteredForElectionException.class, () -> useCase.execute(COMMAND));
    assertEquals(SagaState.FALLIDA, repository.saga.getState());

    verifyNoInteractions(reservations, releases);
  }

  @Test
  void rejectsACitizenDisabledInRenap() {
    when(renap.findCitizenByCui("123")).thenReturn(Optional.of(new Citizen(
        "123", "Ana", "Prueba", LocalDate.of(1990, 1, 1), "01", "0101", false, null)));

    assertThrows(UserInvalidException.class, () -> useCase.execute(COMMAND));

    assertEquals(SagaState.FALLIDA, repository.saga.getState());
    verifyNoInteractions(reservations, releases);
  }

  @Test
  void rejectsARegistrationAfterTheDeadline() {
    RegisterElectoralCommand late =
        new RegisterElectoralCommand(1L, 7L, LocalDate.of(2027, 5, 16));

    assertThrows(ElectionInvalidStateForRegistrationException.class, () -> useCase.execute(late));

    assertEquals(SagaState.FALLIDA, repository.saga.getState());
    verifyNoInteractions(users, renap, reservations, releases);
  }

  @Test
  void unexpectedErrorsDoNotExposeTheirDetail() {
    when(users.findUserById(7L)).thenThrow(new IllegalStateException("detalle interno"));

    assertThrows(IllegalStateException.class, () -> useCase.execute(COMMAND));

    assertFalse(repository.saga.getFailureReason().contains("detalle interno"));
  }

  @Test
  void aFailedAnnouncementDoesNotUndoTheRegistration() {
    doThrow(new IllegalStateException("broker")).when(notifications).publish(any());

    assertEquals(91L, useCase.execute(COMMAND).id());

    assertEquals(SagaState.COMPLETADA, repository.saga.getState());
    verifyNoInteractions(releases);
  }

  private void givenBirthDate(LocalDate birthDate) {
    when(renap.findCitizenByCui("123")).thenReturn(Optional.of(
        new Citizen("123", "Ana", "Prueba", birthDate, "01", "0101", true, null)));
  }

  /** Guarda solo la última SAGA. */
  private static final class InMemorySagas implements IRegistrationSagaRepository {
    private RegistrationSaga saga;
    private List<String> steps;

    @Override
    public void create(RegistrationSaga created) {
      saga = created;
      steps = new ArrayList<>();
    }

    @Override
    public Optional<RegistrationSaga> findByIdForUpdate(UUID sagaId) {
      return Optional.of(saga);
    }

    @Override
    public void update(RegistrationSaga updated) {
      saga = updated;
    }

    @Override
    public void addStep(UUID sagaId, SagaStep step, SagaStepResult result, String detail) {
      steps.add(step + " " + result);
    }

    @Override
    public List<UUID> findIds(SagaState state, OffsetDateTime updatedBefore, int limit) {
      return saga.getState() == state ? List.of(saga.getId()) : List.of();
    }
  }
}

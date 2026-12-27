package com.sa.empadronamiento.feat.registerelectoral.application;

import com.sa.empadronamiento.application.exception.ServiceUnavailableException;
import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.model.ElectoralRegistrationCompletedData;
import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.application.model.UserData;
import com.sa.empadronamiento.application.port.out.IElectionQueryRepository;
import com.sa.empadronamiento.application.saga.RegistrationSagaService;
import com.sa.empadronamiento.application.saga.SeatCompensator;
import com.sa.empadronamiento.domain.ElectionState;
import com.sa.empadronamiento.domain.SagaState;
import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.feat.registerelectoral.application.error.AlreadyRegisteredForElectionException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.CitizenNotFoundForRegistrationException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.ElectionInvalidStateForRegistrationException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.ElectionNotFoundForRegistrationException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.RegistrationRejectedException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.TablesNotFoundException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.UserInvalidAgeException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.UserInvalidException;
import com.sa.empadronamiento.feat.registerelectoral.application.error.UserNotFoundForRegistrationException;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralNotificationPort;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegisterElectoralRepository;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IRegistrationFaultPort;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.ISeatReservationPort;
import com.sa.empadronamiento.feat.registerelectoral.application.port.out.IUserDirectory;
import com.sa.empadronamiento.integrations.renap.api.Citizen;
import com.sa.empadronamiento.integrations.renap.api.IRenap;
import com.sa.empadronamiento.integrations.renap.api.IntegrationException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Orquestador de la SAGA de empadronamiento. No es transaccional: cada paso confirma por separado y,
 * si algo falla después de pedir el lugar, se compensa liberándolo.
 */
@Service
public class RegisterElectoralUseCase {
    private static final Logger LOGGER = LoggerFactory.getLogger(RegisterElectoralUseCase.class);
    private static final int MINIMUM_AGE = 18;
    private static final ZoneId ZONA = ZoneId.of("America/Guatemala");

    private final IUserDirectory userDirectory;
    private final IRenap renapService;
    private final IElectionQueryRepository electionRepository;
    private final ISeatReservationPort seatReservation;
    private final IRegisterElectoralRepository repository;
    private final RegistrationConfirmation confirmation;
    private final RegistrationSagaService sagas;
    private final SeatCompensator compensator;
    private final IRegisterElectoralNotificationPort notificationPort;
    private final Optional<IRegistrationFaultPort> fault;

    public RegisterElectoralUseCase(
            IUserDirectory userDirectory,
            IRenap renapService,
            IElectionQueryRepository electionRepository,
            ISeatReservationPort seatReservation,
            IRegisterElectoralRepository repository,
            RegistrationConfirmation confirmation,
            RegistrationSagaService sagas,
            SeatCompensator compensator,
            IRegisterElectoralNotificationPort notificationPort,
            Optional<IRegistrationFaultPort> fault) {
        this.userDirectory = userDirectory;
        this.renapService = renapService;
        this.electionRepository = electionRepository;
        this.seatReservation = seatReservation;
        this.repository = repository;
        this.confirmation = confirmation;
        this.sagas = sagas;
        this.compensator = compensator;
        this.notificationPort = notificationPort;
        this.fault = fault;
    }

    public RegisterElectoralResult execute(RegisterElectoralCommand command) {
        UUID sagaId = sagas.start(command.electionId(), command.userId());
        SagaStep step = SagaStep.VALIDAR_ELECCION;
        Citizen citizen;
        SeatData seat;
        RegisterElectoralData saved;
        try {
            ElectionData election = validateElection(command);
            sagas.stepCompleted(sagaId, step);

            step = SagaStep.VALIDAR_CIUDADANO;
            citizen = validateCitizen(command, election);
            sagas.stepCompleted(sagaId, step);

            step = SagaStep.RESERVAR_LUGAR;
            seat = reserveSeat(sagaId, command, citizen);
            fault.ifPresent(IRegistrationFaultPort::afterReservation);

            step = SagaStep.REGISTRAR_PADRON;
            saved = confirmation.confirm(sagaId, new RegisterElectoralData(
                    null,
                    command.electionId(),
                    command.userId(),
                    seat.electoralTableId(),
                    citizen.departmentCode(),
                    citizen.municipalityCode(),
                    true,
                    command.registrationDate().atStartOfDay(ZONA).toOffsetDateTime()));
        } catch (RuntimeException exception) {
            undo(sagaId, step, exception);
            throw exception;
        }

        publish(saved, seat);
        return new RegisterElectoralResult(
                saved.id(),
                citizen.cui(),
                citizen.firstNames(),
                citizen.lastNames(),
                citizen.birthDate(),
                citizen.municipalityCode(),
                saved.registeredAt().atZoneSameInstant(ZONA).toLocalDate(),
                saved.electionId(),
                saved.electoralTableId(),
                seat.pollingStationId()
        );
    }

    private ElectionData validateElection(RegisterElectoralCommand command) {
        ElectionData election = electionRepository.findElectionById(command.electionId())
                .orElseThrow(() -> new ElectionNotFoundForRegistrationException(command.electionId()));
        LocalDate deadline = election.voterRegistrationDeadline()
                .atZoneSameInstant(ZONA)
                .toLocalDate();
        if (election.state() != ElectionState.PROGRAMADA || deadline.isBefore(command.registrationDate())) {
            throw new ElectionInvalidStateForRegistrationException(command.electionId());
        }
        if (repository.existsByElectionIdAndUserId(command.electionId(), command.userId())) {
            throw new AlreadyRegisteredForElectionException(command.electionId(), command.userId());
        }
        return election;
    }

    private Citizen validateCitizen(RegisterElectoralCommand command, ElectionData election) {
        UserData user = userDirectory.findUserById(command.userId())
                .orElseThrow(() -> new UserNotFoundForRegistrationException(command.userId()));
        if (!user.active()) {
            throw new UserInvalidException(command.userId());
        }

        Citizen citizen = renapService.findCitizenByCui(user.cui())
                .orElseThrow(() -> new CitizenNotFoundForRegistrationException(command.userId()));
        if (!citizen.enabled() || citizen.birthDate() == null) {
            throw new UserInvalidException(command.userId());
        }

        LocalDate electionDate = election.startDate().atZoneSameInstant(ZONA).toLocalDate();
        if (citizen.birthDate().plusYears(MINIMUM_AGE).isAfter(electionDate)) {
            throw new UserInvalidAgeException(command.userId());
        }
        return citizen;
    }

    private SeatData reserveSeat(UUID sagaId, RegisterElectoralCommand command, Citizen citizen) {
        sagas.requestSeat(sagaId);
        Optional<SeatData> seat = seatReservation.reserve(
                sagaId, command.electionId(), citizen.municipalityCode());
        if (seat.isEmpty()) {
            sagas.seatRejected(sagaId);
            throw new TablesNotFoundException(command.electionId(), citizen.municipalityCode());
        }
        sagas.seatReserved(sagaId, seat.get().electoralTableId());
        return seat.get();
    }

    private void undo(UUID sagaId, SagaStep step, RuntimeException cause) {
        try {
            if (sagas.fail(sagaId, step, reason(cause)) == SagaState.COMPENSANDO) {
                compensator.compensate(sagaId);
            }
        } catch (RuntimeException exception) {
            // La SAGA quedó guardada sin terminar; la recuperación programada la retoma.
            LOGGER.error("Saga left for recovery saga={} step={}", sagaId, step, exception);
        }
    }

    /** El motivo se muestra al ciudadano: los errores inesperados no exponen su detalle. */
    private String reason(RuntimeException cause) {
        if (cause instanceof RegistrationRejectedException
                || cause instanceof ServiceUnavailableException) {
            return cause.getMessage();
        }
        return cause instanceof IntegrationException
                ? "RENAP no está disponible."
                : "Error interno al procesar la solicitud.";
    }

    private void publish(RegisterElectoralData saved, SeatData seat) {
        try {
            notificationPort.publish(new ElectoralRegistrationCompletedData(
                    saved.id(),
                    saved.electionId(),
                    saved.userId(),
                    saved.municipalityCode(),
                    seat.stationCode(),
                    seat.tableCode(),
                    saved.registeredAt()));
        } catch (RuntimeException exception) {
            // El empadronamiento ya está confirmado: un fallo al avisar no lo revierte.
            LOGGER.error("Registration confirmed but not announced registration={}", saved.id(), exception);
        }
    }
}

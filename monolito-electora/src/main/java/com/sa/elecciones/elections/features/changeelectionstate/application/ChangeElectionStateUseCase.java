package com.sa.elecciones.elections.features.changeelectionstate.application;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.ElectionChangeData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import com.sa.elecciones.elections.application.port.out.IElectionChangeRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.domain.PublicOffice;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IChangeElectionStateRepository;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IElectionStateNotificationPort;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeElectionStateUseCase {
  private final IElectionRepository electionRepository;
  private final IChangeElectionStateRepository changeRepository;
  private final IElectionChangeRepository electionChangeRepository;
  private final IElectionStateNotificationPort notificationPort;

  public ChangeElectionStateUseCase(IElectionRepository electionRepository,
      IChangeElectionStateRepository changeRepository,
      IElectionChangeRepository electionChangeRepository,
      IElectionStateNotificationPort notificationPort) {
    this.electionRepository = electionRepository;
    this.changeRepository = changeRepository;
    this.electionChangeRepository = electionChangeRepository;
    this.notificationPort = notificationPort;
  }

  @Transactional
  public ChangeElectionStateResult execute(ChangeElectionStateCommand command) {
    ElectionData current = electionRepository.findElectionByCodeForUpdate(command.electionCode())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"));
    ElectionState next = nextState(current.state());
    OffsetDateTime evaluationDate = command.evaluationDate();
    if (evaluationDate == null) {
      throw new IllegalArgumentException("Evaluation date is required");
    }
    if (current.state() == ElectionState.CONFIGURACION) {
      require(!evaluationDate.isBefore(current.candidacyRegistrationDeadline()),
          "Candidacy registration deadline has not passed");
      require(changeRepository.hasApprovedPresidency(current.id()),
          "At least one approved presidential candidacy is required");
      require(changeRepository.hasAnyStation(current.id()), "At least one polling station is required");
      require(changeRepository.everyStationHasTable(current.id()),
          "Every polling station must have at least one electoral table");
      for (PollingStationData station : changeRepository.findStationsByElectionId(current.id())) {
        require(changeRepository.hasApprovedOffice(current.id(), PublicOffice.ALCALDIA,
                station.municipalityCode()),
            "An approved mayoral candidacy is required for municipality "
                + station.municipalityCode());
      }
    } else if (current.state() == ElectionState.PROGRAMADA) {
      require(!evaluationDate.isBefore(current.startDate()), "Election start time has not arrived");
      require(evaluationDate.isBefore(current.endDate()), "Election end time has already passed");
    } else if (current.state() == ElectionState.ABIERTA) {
      require(!evaluationDate.isBefore(current.endDate()), "Election end time has not arrived");
    }
    ElectionData updated = new ElectionData(current.id(), current.code(), current.name(),
        current.partyRegistrationDeadline(), current.candidacyRegistrationDeadline(),
        current.voterRegistrationDeadline(), current.startDate(), current.endDate(),
        current.createdAt(), evaluationDate, next);
    ElectionData saved = electionRepository.saveElection(updated);
    electionChangeRepository.saveElectionChange(new ElectionChangeData(null, current.id(), current.state(), next,
        command.actorUserId(), evaluationDate));
    notifyNewState(saved, evaluationDate);
    return new ChangeElectionStateResult(saved);
  }

  private void notifyNewState(ElectionData election, OffsetDateTime evaluationDate) {
    if (election.state() == ElectionState.PROGRAMADA) {
      notificationPort.electionScheduled(
          election, findBallotCandidacies(election.id()), evaluationDate);
    } else if (election.state() == ElectionState.ABIERTA) {
      notificationPort.electionOpened(election.id(), evaluationDate);
    } else if (election.state() == ElectionState.CERRADA) {
      notificationPort.electionClosed(election.id(), evaluationDate);
    }
  }

  /** La candidatura no guarda el departamento de su municipio; se toma de los centros de votación. */
  private List<BallotCandidacyData> findBallotCandidacies(Long electionId) {
    Map<String, String> departmentsByMunicipality = new HashMap<>();
    for (PollingStationData station : changeRepository.findStationsByElectionId(electionId)) {
      departmentsByMunicipality.put(station.municipalityCode(), station.departmentCode());
    }
    List<BallotCandidacyData> ballotCandidacies = new ArrayList<>();
    for (CandidacyData candidacy : changeRepository.findApprovedCandidaciesByElectionId(electionId)) {
      String departmentCode = departmentsByMunicipality.get(candidacy.municipalityCode());
      require(candidacy.publicOffice() == PublicOffice.PRESIDENCIA || departmentCode != null,
          "Municipality " + candidacy.municipalityCode() + " has an approved mayoral candidacy"
              + " but no polling station");
      ballotCandidacies.add(new BallotCandidacyData(
          candidacy.id(), candidacy.partyCode(), candidacy.candidateCui(), candidacy.publicOffice(),
          candidacy.municipalityCode(), departmentCode, candidacy.photoFileId()));
    }
    return ballotCandidacies;
  }

  private ElectionState nextState(ElectionState current) {
    return switch (current) {
      case CONFIGURACION -> ElectionState.PROGRAMADA;
      case PROGRAMADA -> ElectionState.ABIERTA;
      case ABIERTA -> ElectionState.CERRADA;
      case CERRADA -> throw new ElectionConflictException(
          "The election becomes PUBLICADA when the voting service publishes the final results");
      case PUBLICADA -> throw new ElectionConflictException("A published election cannot change state");
    };
  }

  private void require(boolean condition, String message) {
    if (!condition) {
      throw new ElectionConflictException(message);
    }
  }
}

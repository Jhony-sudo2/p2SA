package com.sa.elecciones.elections.features.changeelectionstate.application;

import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.ElectionChangeData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.model.PollingStationData;
import com.sa.elecciones.elections.application.port.out.IElectionChangeRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.domain.Election;
import com.sa.elecciones.elections.domain.ElectionState;
import com.sa.elecciones.elections.domain.PublicOffice;
import com.sa.elecciones.elections.domain.SchedulingRequirements;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IChangeElectionStateRepository;
import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IElectionStateNotificationPort;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    OffsetDateTime evaluationDate = command.evaluationDate();
    if (evaluationDate == null) {
      throw new IllegalArgumentException("Evaluation date is required");
    }
    Election election = electionRepository.findElectionByCodeForUpdate(command.electionCode())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"))
        .toDomain();
    ElectionState previousState = election.getState();
    moveToNextState(election, evaluationDate);

    ElectionData saved = electionRepository.saveElection(ElectionData.from(election));
    electionChangeRepository.saveElectionChange(new ElectionChangeData(null, election.getId(),
        previousState, election.getState(), command.actorUserId(), evaluationDate));
    notifyNewState(saved, evaluationDate);
    return new ChangeElectionStateResult(saved);
  }

  /** Las condiciones de cada cambio están en Election. */
  private void moveToNextState(Election election, OffsetDateTime evaluationDate) {
    switch (election.getState()) {
      case CONFIGURACION ->
          election.schedule(findSchedulingRequirements(election.getId()), evaluationDate);
      case PROGRAMADA -> election.open(evaluationDate);
      case ABIERTA -> election.close(evaluationDate);
      case CERRADA -> throw new ElectionConflictException(
          "The election becomes PUBLICADA when the voting service publishes the final results");
      case PUBLICADA -> throw new ElectionConflictException("A published election cannot change state");
    }
  }

  private SchedulingRequirements findSchedulingRequirements(Long electionId) {
    Set<String> municipalitiesWithoutMayor = new LinkedHashSet<>();
    for (PollingStationData station : changeRepository.findStationsByElectionId(electionId)) {
      if (!changeRepository.hasApprovedOffice(
          electionId, PublicOffice.ALCALDIA, station.municipalityCode())) {
        municipalitiesWithoutMayor.add(station.municipalityCode());
      }
    }
    return new SchedulingRequirements(
        changeRepository.hasApprovedPresidency(electionId),
        changeRepository.hasAnyStation(electionId),
        changeRepository.everyStationHasTable(electionId),
        List.copyOf(municipalitiesWithoutMayor));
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
      if (candidacy.publicOffice() == PublicOffice.ALCALDIA && departmentCode == null) {
        throw new ElectionConflictException("Municipality " + candidacy.municipalityCode()
            + " has an approved mayoral candidacy but no polling station");
      }
      ballotCandidacies.add(new BallotCandidacyData(
          candidacy.id(), candidacy.partyCode(), candidacy.candidateCui(), candidacy.publicOffice(),
          candidacy.municipalityCode(), departmentCode, candidacy.photoFileId()));
    }
    return ballotCandidacies;
  }
}

package com.sa.empadronamiento.feat.consultregistration.application;

import com.sa.empadronamiento.application.exception.EmpadronamientoNotFoundException;
import com.sa.empadronamiento.feat.consultregistration.application.port.out.IAssignedTableQuery;
import com.sa.empadronamiento.feat.consultregistration.application.port.out.IRegistrationQueryRepository;
import com.sa.empadronamiento.application.model.ElectionData;
import com.sa.empadronamiento.application.model.ElectoralTableData;
import com.sa.empadronamiento.application.model.PollingStationData;
import com.sa.empadronamiento.application.model.RegisterElectoralData;
import com.sa.empadronamiento.application.port.out.IElectionQueryRepository;
import org.springframework.stereotype.Service;

@Service
public class ConsultRegistrationUseCase {
  private final IRegistrationQueryRepository registrationRepository;
  private final IElectionQueryRepository electionRepository;
  private final IAssignedTableQuery tableQuery;

  public ConsultRegistrationUseCase(
      IRegistrationQueryRepository registrationRepository,
      IElectionQueryRepository electionRepository,
      IAssignedTableQuery tableQuery) {
    this.registrationRepository = registrationRepository;
    this.electionRepository = electionRepository;
    this.tableQuery = tableQuery;
  }

  public ConsultRegistrationResult execute(ConsultRegistrationQuery query) {
    if (query == null || query.electionId() == null || query.userId() == null) {
      throw new IllegalArgumentException("Election and authenticated user are required");
    }
    RegisterElectoralData registration = registrationRepository
        .findByElectionIdAndUserId(query.electionId(), query.userId())
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Electoral registration not found"));
    ElectionData election = electionRepository.findElectionById(query.electionId())
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Election not found"));
    ElectoralTableData table = tableQuery.findTableById(registration.electoralTableId())
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Assigned electoral table not found"));
    PollingStationData station = tableQuery.findStationById(table.pollingStationId())
        .orElseThrow(() -> new EmpadronamientoNotFoundException("Assigned polling station not found"));
    return new ConsultRegistrationResult(registration, election, station, table);
  }
}

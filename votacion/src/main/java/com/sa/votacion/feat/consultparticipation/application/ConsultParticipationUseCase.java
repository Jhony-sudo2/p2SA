package com.sa.votacion.feat.consultparticipation.application;

import com.sa.votacion.application.exception.VotacionesConflictException;
import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.model.ParticipationCountData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.service.MunicipalityDepartments;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.feat.consultparticipation.application.port.out.IConsultParticipationRepository;
import com.sa.votacion.feat.consultparticipation.application.port.out.IRegisteredVotersQuery;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;

@Service
public class ConsultParticipationUseCase {
  private static final String NATIONAL_SCOPE = "NACIONAL";
  private static final String DEPARTMENT_SCOPE = "DEPARTAMENTAL";
  private static final String MUNICIPAL_SCOPE = "MUNICIPAL";
  private final IElectionQueryRepository electionRepository;
  private final IRegisteredVotersQuery registeredVotersQuery;
  private final IConsultParticipationRepository participationRepository;

  public ConsultParticipationUseCase(
      IElectionQueryRepository electionRepository,
      IRegisteredVotersQuery registeredVotersQuery,
      IConsultParticipationRepository participationRepository) {
    this.electionRepository = electionRepository;
    this.registeredVotersQuery = registeredVotersQuery;
    this.participationRepository = participationRepository;
  }

  public ConsultParticipationResult execute(ConsultParticipationQuery query) {
    if (query == null || query.electionId() == null) {
      throw new IllegalArgumentException("Election id is required");
    }
    ElectionData election = electionRepository.findElectionById(query.electionId())
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    if (election.state() != ElectionState.ABIERTA
        && election.state() != ElectionState.CERRADA
        && election.state() != ElectionState.PUBLICADA) {
      throw new VotacionesConflictException("Participation is available only after voting opens");
    }
    Map<String, ParticipationCountData> byMunicipality = countByMunicipality(query.electionId());
    Map<String, String> municipalityDepartments = MunicipalityDepartments.from(
        electionRepository.findApprovedCandidaciesByElectionId(query.electionId()));
    for (ParticipationCountData count : byMunicipality.values()) {
      municipalityDepartments.putIfAbsent(count.municipalityCode(), count.departmentCode());
    }

    String municipalityCode = normalize(query.municipalityCode());
    String departmentCode = normalize(query.departmentCode());
    if (municipalityCode != null) {
      String municipalityDepartment = municipalityDepartments.get(municipalityCode);
      if (municipalityDepartment == null) {
        throw new VotacionesNotFoundException("Municipality is not part of this election");
      }
      if (departmentCode != null && !departmentCode.equals(municipalityDepartment)) {
        throw new IllegalArgumentException("Municipality does not belong to the requested department");
      }
      return new ConsultParticipationResult(query.electionId(), List.of(metric(
          MUNICIPAL_SCOPE, municipalityCode, byMunicipality.get(municipalityCode))));
    }
    if (departmentCode != null) {
      List<String> departmentMunicipalities = municipalityDepartments.entrySet().stream()
          .filter(entry -> departmentCode.equals(entry.getValue()))
          .map(Map.Entry::getKey)
          .toList();
      if (departmentMunicipalities.isEmpty()) {
        throw new VotacionesNotFoundException("Department is not part of this election");
      }
      long registered = 0;
      long participants = 0;
      List<ParticipationMetricData> metrics = new ArrayList<>();
      for (String code : departmentMunicipalities) {
        ParticipationCountData data = byMunicipality.get(code);
        metrics.add(metric(MUNICIPAL_SCOPE, code, data));
        registered += registered(data);
        participants += participants(data);
      }
      metrics.add(0, metric(DEPARTMENT_SCOPE, departmentCode, registered, participants));
      return new ConsultParticipationResult(query.electionId(), metrics);
    }

    Map<String, long[]> departments = new TreeMap<>();
    long nationalRegistered = 0;
    long nationalParticipants = 0;
    List<ParticipationMetricData> municipalMetrics = new ArrayList<>();
    for (Map.Entry<String, String> entry : municipalityDepartments.entrySet()) {
      ParticipationCountData data = byMunicipality.get(entry.getKey());
      long registered = registered(data);
      long participants = participants(data);
      long[] departmentTotals = departments.computeIfAbsent(entry.getValue(), ignored -> new long[2]);
      departmentTotals[0] += registered;
      departmentTotals[1] += participants;
      nationalRegistered += registered;
      nationalParticipants += participants;
      municipalMetrics.add(metric(MUNICIPAL_SCOPE, entry.getKey(), registered, participants));
    }
    List<ParticipationMetricData> metrics = new ArrayList<>();
    metrics.add(metric(NATIONAL_SCOPE, NATIONAL_SCOPE, nationalRegistered, nationalParticipants));
    departments.forEach((code, totals) ->
        metrics.add(metric(DEPARTMENT_SCOPE, code, totals[0], totals[1])));
    metrics.addAll(municipalMetrics);
    return new ConsultParticipationResult(query.electionId(), metrics);
  }

  private Map<String, ParticipationCountData> countByMunicipality(Long electionId) {
    Map<String, Long> participants =
        participationRepository.countParticipantsByMunicipality(electionId);
    Map<String, ParticipationCountData> byMunicipality = new LinkedHashMap<>();
    for (RegisteredVotersData voters : registeredVotersQuery.countRegisteredVoters(electionId)) {
      byMunicipality.put(voters.municipalityCode(), new ParticipationCountData(
          voters.departmentCode(), voters.municipalityCode(), voters.registeredVoters(),
          participants.getOrDefault(voters.municipalityCode(), 0L)));
    }
    return byMunicipality;
  }

  private ParticipationMetricData metric(
      String scope, String scopeCode, ParticipationCountData data) {
    return metric(scope, scopeCode, registered(data), participants(data));
  }

  private ParticipationMetricData metric(
      String scope, String scopeCode, long registered, long participants) {
    BigDecimal participationPercentage = registered == 0
        ? BigDecimal.ZERO.setScale(2)
        : BigDecimal.valueOf(participants).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(registered), 2, RoundingMode.HALF_UP);
    BigDecimal abstentionPercentage = BigDecimal.valueOf(100)
        .subtract(participationPercentage).setScale(2, RoundingMode.HALF_UP);
    return new ParticipationMetricData(
        scope, scopeCode, registered, participants, participationPercentage, abstentionPercentage);
  }

  private long registered(ParticipationCountData data) {
    return data == null ? 0 : data.registeredVoters();
  }

  private long participants(ParticipationCountData data) {
    return data == null ? 0 : data.participants();
  }

  private String normalize(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }
}

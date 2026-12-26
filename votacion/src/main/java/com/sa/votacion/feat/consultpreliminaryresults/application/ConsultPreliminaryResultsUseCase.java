package com.sa.votacion.feat.consultpreliminaryresults.application;

import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.model.ElectionData;
import com.sa.votacion.application.model.ElectionResultData;
import com.sa.votacion.application.model.PublishedElectionResultsData;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.domain.ElectionState;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultPreliminaryResultsUseCase {
  private final IElectionQueryRepository electionRepository;
  private final IElectionResultsRepository resultsRepository;

  public ConsultPreliminaryResultsUseCase(
      IElectionQueryRepository electionRepository, IElectionResultsRepository resultsRepository) {
    this.electionRepository = electionRepository;
    this.resultsRepository = resultsRepository;
  }

  @Transactional(readOnly = true)
  public ConsultPreliminaryResultsResult execute(ConsultPreliminaryResultsQuery query) {
    if (query == null || query.electionId() == null) {
      throw new IllegalArgumentException("Election id is required");
    }
    ElectionData election = electionRepository.findElectionById(query.electionId())
        .orElseThrow(() -> new VotacionesNotFoundException("Election not found"));
    if (election.state() != ElectionState.CERRADA && election.state() != ElectionState.PUBLICADA) {
      throw new VotacionesNotFoundException("Preliminary results have not been published");
    }
    String scope = normalizeScope(query.scope());
    String scopeCode = normalizeScopeCode(scope, query.scopeCode());
    List<ElectionResultData> results = resultsRepository.findByElectionAndScope(
        query.electionId(), scope, scopeCode);
    if (results.isEmpty() || results.stream().anyMatch(result -> !"PRELIMINAR".equals(result.publicationState()))) {
      throw new VotacionesNotFoundException("Preliminary results have not been published for this scope");
    }
    return new ConsultPreliminaryResultsResult(new PublishedElectionResultsData(
        election.id(), election.code(), election.name(), scope, scopeCode, "PRELIMINAR", results));
  }

  static String normalizeScope(String scope) {
    if (scope == null || scope.isBlank()) {
      throw new IllegalArgumentException("Scope is required");
    }
    String normalized = scope.trim().toUpperCase(Locale.ROOT);
    if (!List.of("NACIONAL", "DEPARTAMENTAL", "MUNICIPAL").contains(normalized)) {
      throw new IllegalArgumentException("Scope must be NACIONAL, DEPARTAMENTAL or MUNICIPAL");
    }
    return normalized;
  }

  static String normalizeScopeCode(String scope, String scopeCode) {
    if ("NACIONAL".equals(scope)) {
      return "NACIONAL";
    }
    if (scopeCode == null || scopeCode.isBlank()) {
      throw new IllegalArgumentException("Scope code is required for departmental and municipal results");
    }
    return scopeCode.trim();
  }
}

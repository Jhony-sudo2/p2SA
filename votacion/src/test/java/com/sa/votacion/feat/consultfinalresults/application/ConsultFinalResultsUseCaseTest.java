package com.sa.votacion.feat.consultfinalresults.application;

import static com.sa.votacion.VotacionesTestFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.sa.votacion.application.exception.VotacionesNotFoundException;
import com.sa.votacion.application.port.out.IElectionQueryRepository;
import com.sa.votacion.application.port.out.IElectionResultsRepository;
import com.sa.votacion.domain.ElectionState;
import com.sa.votacion.domain.PublicOffice;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConsultFinalResultsUseCaseTest {
  @Mock private IElectionQueryRepository electionRepository;
  @Mock private IElectionResultsRepository resultsRepository;
  @InjectMocks private ConsultFinalResultsUseCase useCase;

  @Test
  void returnsDefinitiveResultsForPublishedElection() {
    when(electionRepository.findElectionById(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.PUBLICADA)));
    when(resultsRepository.findByElectionAndScope(ELECTION_ID, "NACIONAL", "NACIONAL"))
        .thenReturn(List.of(result(PublicOffice.PRESIDENCIA, "NACIONAL", "NACIONAL", "DEFINITIVO")));

    ConsultFinalResultsResult result = useCase.execute(
        new ConsultFinalResultsQuery(ELECTION_ID, "NACIONAL", "NACIONAL"));

    assertEquals("DEFINITIVO", result.results().publicationState());
    assertEquals("ELEC-2027", result.results().electionCode());
    assertEquals(1, result.results().results().size());
  }

  @Test
  void doesNotExposeFinalResultsBeforeElectionIsPublished() {
    when(electionRepository.findElectionById(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.CERRADA)));

    assertThrows(VotacionesNotFoundException.class,
        () -> useCase.execute(new ConsultFinalResultsQuery(ELECTION_ID, "NACIONAL", "NACIONAL")));
  }

  @Test
  void rejectsFinalResultsThatAreNotDefinitive() {
    when(electionRepository.findElectionById(ELECTION_ID))
        .thenReturn(Optional.of(election(ElectionState.PUBLICADA)));
    when(resultsRepository.findByElectionAndScope(ELECTION_ID, "NACIONAL", "NACIONAL"))
        .thenReturn(List.of(result(PublicOffice.PRESIDENCIA, "NACIONAL", "NACIONAL", "PRELIMINAR")));

    assertThrows(VotacionesNotFoundException.class,
        () -> useCase.execute(new ConsultFinalResultsQuery(ELECTION_ID, "NACIONAL", "NACIONAL")));
  }
}

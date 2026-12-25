package com.sa.votacion.infrastructure.results;

import com.sa.elecciones.elections.features.changeelectionstate.application.port.out.IElectionResultsPort;
import com.sa.votacion.feat.closetally.application.CloseAndTallyCommand;
import com.sa.votacion.feat.closetally.application.CloseAndTallyUseCase;
import com.sa.votacion.feat.publishfinalresults.application.PublishFinalResultsCommand;
import com.sa.votacion.feat.publishfinalresults.application.PublishFinalResultsUseCase;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;

@Service
public class ElectionResultsService implements IElectionResultsPort {
  private final CloseAndTallyUseCase closeAndTallyUseCase;
  private final PublishFinalResultsUseCase publishFinalResultsUseCase;

  public ElectionResultsService(
      CloseAndTallyUseCase closeAndTallyUseCase,
      PublishFinalResultsUseCase publishFinalResultsUseCase) {
    this.closeAndTallyUseCase = closeAndTallyUseCase;
    this.publishFinalResultsUseCase = publishFinalResultsUseCase;
  }

  @Override
  public void closeAndTally(Long electionId, OffsetDateTime evaluationDate) {
    closeAndTallyUseCase.execute(new CloseAndTallyCommand(electionId, evaluationDate));
  }

  @Override
  public void publishFinalResults(Long electionId, OffsetDateTime publicationDate) {
    publishFinalResultsUseCase.execute(new PublishFinalResultsCommand(electionId, publicationDate));
  }
}

package com.sa.elecciones.elections.infrastructure.events;

import com.sa.elecciones.elections.application.model.ReviewCompleted;
import com.sa.elecciones.elections.application.port.out.IFileStorage;
import com.sa.elecciones.elections.domain.PoliticalState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Hace público el logotipo del partido o la foto de la candidatura cuando su aprobación queda confirmada. */
@Component
public class ApprovedMediaPublisher {
  private static final Logger LOGGER = LoggerFactory.getLogger(ApprovedMediaPublisher.class);

  private final IFileStorage fileStorage;

  public ApprovedMediaPublisher(IFileStorage fileStorage) {
    this.fileStorage = fileStorage;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void publish(ReviewCompletionEvent completionEvent) {
    ReviewCompleted review = completionEvent.reviewCompleted();
    if (review.state() != PoliticalState.APROBADO || review.publicMediaFileId() == null) {
      return;
    }
    try {
      fileStorage.makePublic(review.publicMediaFileId());
    } catch (RuntimeException exception) {
      // La aprobación ya está confirmada: un fallo del almacenamiento no la revierte.
      LOGGER.error("Review approved but its media was not published itemType={} itemId={}",
          review.itemType(), review.itemId(), exception);
    }
  }
}

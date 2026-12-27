package com.sa.elecciones.elections.infrastructure.events;

import com.sa.elecciones.elections.application.model.ReviewCompleted;
import com.sa.elecciones.elections.application.port.out.IReviewCompletionPort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adaptador del puerto. La revisión todavía no está confirmada en este momento, así que solo avisa
 * dentro del monolito; {@link RevisionResueltaPublisher} la envía a RabbitMQ después del commit.
 */
@Component
public class ReviewCompletionPublisher implements IReviewCompletionPort {
  private final ApplicationEventPublisher applicationEventPublisher;

  public ReviewCompletionPublisher(ApplicationEventPublisher applicationEventPublisher) {
    this.applicationEventPublisher = applicationEventPublisher;
  }

  @Override
  public void publish(ReviewCompleted reviewCompleted) {
    applicationEventPublisher.publishEvent(new ReviewCompletionEvent(reviewCompleted));
  }
}

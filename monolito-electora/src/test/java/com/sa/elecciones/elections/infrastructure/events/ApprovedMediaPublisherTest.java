package com.sa.elecciones.elections.infrastructure.events;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.sa.elecciones.elections.application.model.ReviewCompleted;
import com.sa.elecciones.elections.application.port.out.IFileStorage;
import com.sa.elecciones.elections.domain.PoliticalState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ApprovedMediaPublisherTest {
  private static final String LOGO = "parties/logos/logo.png";

  private final IFileStorage fileStorage = mock(IFileStorage.class);
  private final ApprovedMediaPublisher publisher = new ApprovedMediaPublisher(fileStorage);

  @Test
  void publishesTheMediaOfAnApprovedRequest() {
    publisher.publish(review(PoliticalState.APROBADO));
    verify(fileStorage).makePublic(LOGO);
  }

  @ParameterizedTest
  @EnumSource(value = PoliticalState.class, names = "APROBADO", mode = EnumSource.Mode.EXCLUDE)
  void keepsTheMediaPrivateInAnyOtherState(PoliticalState state) {
    publisher.publish(review(state));
    verifyNoInteractions(fileStorage);
  }

  @Test
  void aStorageFailureDoesNotAffectTheConfirmedReview() {
    doThrow(new IllegalStateException("storage down")).when(fileStorage).makePublic(LOGO);
    assertDoesNotThrow(() -> publisher.publish(review(PoliticalState.APROBADO)));
  }

  private ReviewCompletionEvent review(PoliticalState state) {
    return new ReviewCompletionEvent(new ReviewCompleted(1L, "PARTY", 2L, state, null, LOGO));
  }
}

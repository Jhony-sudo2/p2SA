package com.sa.empadronamiento.feat.consultsaga.web;

import com.sa.empadronamiento.domain.RegistrationSaga;
import com.sa.empadronamiento.feat.consultsaga.application.SagaDetail;
import com.sa.empadronamiento.feat.consultsaga.application.SagaPage;

final class Mapper {
  private Mapper() {}

  static RegistrationRequestResponse toRequestResponse(RegistrationSaga saga) {
    return new RegistrationRequestResponse(saga.getId(), saga.getElectionId(), saga.getState(),
        saga.getFailureReason(), saga.getCreatedAt(), saga.getUpdatedAt());
  }

  static SagaResponse toResponse(RegistrationSaga saga) {
    return new SagaResponse(saga.getId(), saga.getElectionId(), saga.getUserId(), saga.getState(),
        saga.getElectoralTableId(), saga.getFailureReason(), saga.getReleaseAttempts(),
        saga.getCreatedAt(), saga.getUpdatedAt());
  }

  static SagaPageResponse toResponse(SagaPage page) {
    return new SagaPageResponse(page.items().stream().map(Mapper::toResponse).toList(), page.total());
  }

  static SagaDetailResponse toResponse(SagaDetail detail) {
    return new SagaDetailResponse(toResponse(detail.saga()), detail.steps());
  }
}

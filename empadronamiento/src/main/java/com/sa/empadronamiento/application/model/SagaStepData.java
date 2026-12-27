package com.sa.empadronamiento.application.model;

import com.sa.empadronamiento.domain.SagaStep;
import com.sa.empadronamiento.domain.SagaStepResult;
import java.time.OffsetDateTime;

public record SagaStepData(
    SagaStep step, SagaStepResult result, String detail, OffsetDateTime occurredAt) {}

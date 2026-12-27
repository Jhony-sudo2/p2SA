package com.sa.empadronamiento.feat.consultsaga.application;

import com.sa.empadronamiento.application.model.SagaStepData;
import com.sa.empadronamiento.domain.RegistrationSaga;
import java.util.List;

public record SagaDetail(RegistrationSaga saga, List<SagaStepData> steps) {}
